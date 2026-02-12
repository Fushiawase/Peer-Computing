package fr.uge.Context;

import fr.uge.Application.Application;
import fr.uge.Application.ComputeUnit;
import fr.uge.Application.OpcodeMask;
import fr.uge.Enums.ApplicationType;
import fr.uge.Enums.TransfertType;
import fr.uge.Payload.Payload;
import fr.uge.Reader.TrameReader;

import java.io.*;
import java.nio.ByteBuffer;
import java.nio.channels.Channel;
import java.nio.channels.SelectionKey;
import java.nio.channels.SocketChannel;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Objects;

import fr.uge.Trame.Trame;
import fr.uge.Trame.TrameTransfert;

import static fr.uge.Application.Application.BUFFER_SIZE;

public sealed class Context permits DaughterContext, HttpContext, MotherContext {
    final SelectionKey key;
    final SocketChannel sc;
    private static final Charset UTF8 = StandardCharsets.UTF_8;
    private final ByteBuffer bufferIn = ByteBuffer.allocate(BUFFER_SIZE);
    private final ByteBuffer bufferOut = ByteBuffer.allocate(BUFFER_SIZE);

    private ArrayDeque<Trame> trames = new ArrayDeque<>();

    private final TrameReader trameReader = new TrameReader();
    protected final Application application;
    final OpcodeMask mask = new OpcodeMask();
    private boolean closed = false;

    protected Context(Application application, SelectionKey key) {
        Objects.requireNonNull(application);
        Objects.requireNonNull(key);
        this.key = key;
        this.sc = (SocketChannel) key.channel();
        this.application = application;
    }

    private void processIn() {
        for (;;) {
            var status = trameReader.process(bufferIn);
            switch (status) {
                case DONE:
                    var trame = trameReader.get();
                    //System.out.println(trame.getClass().getName() + " " + trame.payload().getClass().getName());
                    processTrame(trame);
                    trameReader.reset();
                    break;
                case REFILL:
                    return;
                case ERROR:
                    silentlyClose();
                    return;
            }
        }
    }
    
    public void processTrame(Trame trame) {
        Objects.requireNonNull(trame);
    	if(!mask.isAccepted(trame.payload().opcode()))
    		return;

        if(isConcerned(trame))
            treatTrame(trame);

        switch(trame.transfertType()){
            case BROADCAST :
                application.broadcast(trame);
                break;
            case TRANSFERT:
                application.transfert(trame);
                break;
            case LOCAL : break;
            default : throw new RuntimeException("Trame not handled yet");
        }
    }

    private boolean isConcerned(Trame trame){
        Objects.requireNonNull(trame);
        return trame.transfertType() == TransfertType.LOCAL
                || trame.transfertType() == TransfertType.BROADCAST
                || (trame.transfertType() == TransfertType.TO_ROOT && application.applicationType == ApplicationType.ROOT)
                || (trame.transfertType() == TransfertType.TRANSFERT && trame.idDst().equals(application.localAddress));
    }

    protected void treatTrame(Trame trame){
        Objects.requireNonNull(trame);
        switch(trame.payload().opcode()){
            case MESSAGE -> System.out.println(((Payload.MessagePayload) trame.payload()).message());
            case ADD_NODE -> {
            	var add_node = (Payload.AddNode) trame.payload();
            	application.newConnection(add_node.daughter(), trame.idSrc(), this);
            }
            case WORK_REQUEST -> {
            	var work_request = (Payload.work_Request) trame.payload();
                var request = new ComputeUnit.Request(work_request.request_id(), trame.idSrc(), work_request.checker());
                var noHandlerAvailable = !application.computeUnit.handlerAvailableForRequest(request);
                //System.out.println(noHandlerAvailable);
            	if(noHandlerAvailable || application.deconnexionManager.isDisconnecting)
                    return;

                var nb_accepted = Math.min(work_request.nb_uc_max(), ComputeUnit.VALUES_PER_THREAD);
                var work_response = new TrameTransfert();
                work_response.assignIdSrc(application.localAddress);
                work_response.assignIdDst(trame.idSrc());
                work_response.assignPayload(new Payload.work_Response(work_request.request_id(), nb_accepted));
                application.computeUnit.createRequest(request);
                application.transfert(work_response);
            }
            case WORK_RESPONSE -> {
            	var workResponse = (Payload.work_Response) trame.payload();
            	var workAssignment = new TrameTransfert();
                workAssignment.assignIdSrc(application.localAddress);
                workAssignment.assignIdDst(trame.idSrc());
                workAssignment.assignPayload(new Payload.work_Assignement(workResponse.request_id(), application.valuesUnit.takeValues(workResponse.nb_uc())));
                application.transfert(workAssignment);
            }
            case WORK_ASSIGNEMENT -> {
                var workAssignment = (Payload.work_Assignement) trame.payload();
                application.computeUnit.launchRequestWithValues(new ComputeUnit.Request(workAssignment.request_id(), trame.idSrc()), workAssignment.ranges());
            }
            case WORK_RESPONSE_RESULT -> {
                var workResult = (Payload.Work_Response_Result) trame.payload();
                var response = workResult.response();
                switch(response.code()){
                    case (byte) 0:
                        var result = response.result();
                        application.valuesUnit.addResult(response.value(), result, workResult.requestId());
                        break;
                    default:
                        System.out.println("Y'a un pb mon reuf");
                        break;
                }
            }
            case DISCONNECTED -> {
                System.out.println("received a disconnected");
                var disconnected = (Payload.disconnecter) trame.payload();
                var disconnectedId = disconnected.id();
                if(disconnectedId.equals(application.localAddress)) {
                    application.allSilentlyClose();
                    System.exit(0);
                }
                else
                    application.removeConnection(disconnectedId::equals);
                System.out.println(application.routingTable);
            }
            case THREAD_AVAILABLE -> {
                var threadAvailable = (Payload.Thread_Available) trame.payload();
                application.valuesUnit.applicationNowAvailable(threadAvailable.fromApplication());
            }
            default -> throw new IllegalArgumentException("Unexpected value: " + trame.payload());
        }
    }

    public void queueTrame(Trame trame) {
        Objects.requireNonNull(trame);
        trames.add(trame);
        processOut();
    }

    private void processOut() {
        var trame = trames.pop();
        if(trame == null)
        	return;

        var encodedTrame = trame.encode();
        bufferOut.put(encodedTrame);

        updateInterestOps();
    }

    public void doWrite() throws IOException {
        bufferOut.flip();
        sc.write(bufferOut);
        bufferOut.compact();
        updateInterestOps();
    }

    public void doRead() throws IOException {
        if(sc.read(bufferIn) == -1) {
            closed = true;
            silentlyClose();
        }
        processIn();
        updateInterestOps();
    }

    private void updateInterestOps() {
        if(!key.isValid())
            return;

        int interested = 0;

        if(bufferOut.position() > 0 && !closed ) {
            interested |= SelectionKey.OP_WRITE;
        }
        if(bufferIn.hasRemaining() && !closed) {
            interested |= SelectionKey.OP_READ;
        }
        key.interestOps(interested);
    }

    public void silentlyClose() {
        Channel sc = (Channel) key.channel();
        try {
            sc.close();
        } catch (IOException e) {
            // ignore exception
        }
    }
}

