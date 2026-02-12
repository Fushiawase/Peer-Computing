package fr.uge.Reader.payload;

import fr.uge.Enums.Opcode;
import fr.uge.Payload.Payload;
import fr.uge.Reader.*;

import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.util.List;

public class UniversalReader implements Reader<Payload> {

    private enum State{
        WAITING_BYTE, WAITING_CONNECT, WAITING_CONNECT_KO ,WAITING_CONNECT_OK ,WAITING_ADD_NODE,WAITING_WORKREQUEST,
        WAITING_WORKRESPONSE, WAITING_WORK_ASSIGNEMENT, WAITING_RESPONSE, WAITING_WORK_RESPONSE_RESULT, WAITING_DECONNEXION_REQUEST
        ,WAITING_DECONNEXION_DENIED, WAITING_DECONNEXION_GRANTED, WAITING_PLEASE_RECONNECT, WAITING_DISCONNECTED, WAITING_RECONNECT
        , WAITING_LIST, WAITING_ID,WAITING_REQUESTID,WAITING_CHECKER,WAITING_RANGE, WAITING_NB_UC,
        WAITING_RANGES_LIST, DONE;
    }
    private final ByteReader byteReader = new ByteReader();
    private final SocketReader screader = new SocketReader();

    private final ListRangeReader listRangeReader = new ListRangeReader();
    private List<Payload.Range> ranges;

    private byte type;
    private long nb_uc_max;

    private Payload.Response response;

    private InetSocketAddress id_dst;
    private long request_id;
    private State state = State.WAITING_BYTE;
    private final LongReader  longReader = new LongReader();
    private final CheckerReader checkerReader = new CheckerReader();
    private final RangeReader rangeReader = new RangeReader();
    private final ListIdReader listidreader = new ListIdReader();
    private InetSocketAddress id;
    private List<InetSocketAddress> listid;
    private State readerState = null;
    private Payload.Range range;
    private final ResponseReader responseReader = new ResponseReader();

    private Payload.CheckerInfo checker;

    @Override
    public ProcessStatus process(ByteBuffer buffer) {
            if( state == State.WAITING_BYTE ) {
                var status = byteReader.process(buffer);
                if (status != ProcessStatus.DONE) {
                    return status;
                }
                type = byteReader.get();
                System.out.println(type);
                switch (type) {
                    case (byte) 0 -> {
                        state = State.WAITING_ID;
                        readerState = State.WAITING_CONNECT;
                    }
                    case (byte) 1 -> {
                        state = State.WAITING_ID;
                        readerState = State.WAITING_CONNECT_OK;
                    }
                    case (byte) 2 -> {
                        state = State.DONE;
                        readerState = State.WAITING_CONNECT_KO;
                        return ProcessStatus.DONE;
                    }
                    //TODO
                    case (byte) 3, (byte) 4 -> {
                        state = State.WAITING_ID;
                        readerState = State.WAITING_ADD_NODE;
                    }
                    case (byte) 5 -> {
                        state = State.WAITING_REQUESTID;
                        readerState = State.WAITING_WORKREQUEST;
                        System.out.println(readerState);
                    }
                    case (byte) 6 -> {
                        state = State.WAITING_REQUESTID;
                        readerState = State.WAITING_WORKRESPONSE;
                    }
                    case (byte) 7 -> {
                        state = State.WAITING_REQUESTID;
                        readerState = State.WAITING_WORK_ASSIGNEMENT;

                    }

                    case (byte) 8 -> {
                        //TODO
                    }
                    case (byte) 9 -> {
                        state = State.WAITING_REQUESTID;
                        readerState = State.WAITING_WORK_RESPONSE_RESULT;
                    }
                    case (byte) 10 -> {
                        state = State.WAITING_LIST;
                        readerState = State.WAITING_DECONNEXION_REQUEST;

                    }
                    case (byte) 11 -> {
                        state = State.DONE;
                        readerState = State.WAITING_DECONNEXION_DENIED;
                        return ProcessStatus.DONE;
                    }
                    case (byte) 12 -> {
                        state = State.DONE;
                        readerState = State.WAITING_DECONNEXION_GRANTED;
                        return ProcessStatus.DONE;
                    }
                    case (byte) 13 -> {
                        state = State.WAITING_ID;
                        readerState = State.WAITING_PLEASE_RECONNECT;
                    }
                    case (byte) 14 -> {
                        state = State.WAITING_ID;
                        readerState = State.WAITING_DISCONNECTED;
                    }
                    case (byte) 15 -> {
                        state = State.WAITING_ID;
                        readerState = State.WAITING_RECONNECT;
                    }
                }
            }
            if(state ==  State.WAITING_ID) {
                var status2 = screader.process(buffer);
                if (status2 != ProcessStatus.DONE) {
                    return status2;
                }
                if (id != null) {
                    id_dst = (screader.get());
                } else {
                    id = (screader.get());
                }
                switch (readerState) {
                    case WAITING_CONNECT, WAITING_ADD_NODE, WAITING_PLEASE_RECONNECT -> {
                        state = State.DONE;
                        return ProcessStatus.DONE;
                    }
                    case WAITING_CONNECT_OK, WAITING_RECONNECT -> state = State.WAITING_LIST;
                    case WAITING_DISCONNECTED -> {
                        if (id_dst == null) {
                            screader.reset();
                            state = State.WAITING_ID;
                        } else {
                            state = State.DONE;
                            return ProcessStatus.DONE;
                        }
                    }
                }
            }
            if(state == State.WAITING_LIST) {
                var status3 = listidreader.process(buffer);
                if (status3 != ProcessStatus.DONE) {
                    return status3;
                }
                listid = (listidreader.get());
                switch (readerState) {
                    case WAITING_CONNECT_OK, WAITING_DECONNEXION_REQUEST, WAITING_RECONNECT -> {
                        state = State.DONE;
                        return ProcessStatus.DONE;
                    }
                }
            }
            if(state == State.WAITING_REQUESTID) {
                var status4 = longReader.process(buffer);
                if (status4 != ProcessStatus.DONE) {
                    return status4;
                }
                request_id = longReader.get();
                System.out.println(request_id);
                switch (readerState) {
                    case WAITING_WORKREQUEST -> {
                        state = State.WAITING_CHECKER;
                        longReader.reset();
                    }
                    case WAITING_WORKRESPONSE -> {
                        state = State.WAITING_NB_UC;
                        longReader.reset();
                    }
                    case WAITING_WORK_ASSIGNEMENT -> {
                        state = State.WAITING_RANGES_LIST;
                    }
                    case WAITING_WORK_RESPONSE_RESULT -> {
                        state = State.WAITING_RESPONSE;
                    }
                }
            }
            if(state ==  State.WAITING_CHECKER) {
                var status5 = checkerReader.process(buffer);
                if (status5 != ProcessStatus.DONE) {
                    return status5;
                }
                // seulemnt WORKREQUEST a un checker donc on a pas besoin de faire de switch
                checker = checkerReader.get();
                state = State.WAITING_RANGE;
            }
            if(state  == State.WAITING_RANGE) {
                var status6 = rangeReader.process(buffer);
                if (status6 != ProcessStatus.DONE) {
                    return status6;
                }
                range = rangeReader.get();
                System.out.println(range);
                state = State.WAITING_NB_UC;
            }
            if(state  == State.WAITING_NB_UC) {
                var status7 = longReader.process(buffer);
                if (status7 != ProcessStatus.DONE) {
                    return status7;
                }
                nb_uc_max = longReader.get();
                System.out.println(nb_uc_max);
                state = State.DONE;
                System.out.println(readerState);
                return ProcessStatus.DONE;
            }
            if(state  == State.WAITING_RANGES_LIST) {
                var status8 = listRangeReader.process(buffer);
                if (status8 != ProcessStatus.DONE) {
                    return status8;
                }
                ranges = listRangeReader.get();
                state = State.DONE;
                return ProcessStatus.DONE;
            }
            if(state  == State.WAITING_RESPONSE) {
                var status9 = responseReader.process(buffer);
                if (status9 != ProcessStatus.DONE)
                    return status9;
                response = responseReader.get();
                System.out.println(response);
                state = State.DONE;
                return ProcessStatus.DONE;
            }
            throw new IllegalStateException();
    }


    @Override
    public Payload get() {
        if(state != State.DONE){
            throw new IllegalStateException();
        }
        return switch (readerState) {
            case WAITING_CONNECT -> new Payload.Connect(id);
            case WAITING_CONNECT_OK -> new Payload.Connect_OK(id, listid);
            case WAITING_CONNECT_KO -> new Payload.Connect_KO();
            case WAITING_ADD_NODE -> new Payload.AddNode(id);
            case WAITING_WORKREQUEST -> new Payload.work_Request(request_id, checker, range, nb_uc_max);
            case WAITING_WORKRESPONSE -> new Payload.work_Response(request_id, nb_uc_max);
            case WAITING_WORK_ASSIGNEMENT -> new Payload.work_Assignement(request_id, ranges);
            case WAITING_WORK_RESPONSE_RESULT -> new Payload.Work_Response_Result(request_id, response);
            case WAITING_DECONNEXION_REQUEST -> new Payload.Deconnexion_REQUEST(listid);
            case WAITING_DECONNEXION_DENIED -> new Payload.deconnexion_Denie();
            case WAITING_DECONNEXION_GRANTED -> new Payload.deconnexion_Granted();
            case WAITING_PLEASE_RECONNECT -> new Payload.please_RECONNECT(id);
            case WAITING_DISCONNECTED -> new Payload.disconnecter(id, id_dst);
            case WAITING_RECONNECT -> new Payload.RECONNECT(id, listid);
            default -> throw new IllegalStateException("WAITING inconnu pour faire un payload");
        };
    }

    @Override
    public void reset() {
        readerState = null;
        state = State.WAITING_BYTE;
        responseReader.reset();
        rangeReader.reset();
        longReader.reset();
        byteReader.reset();
        checkerReader.reset();
        listRangeReader.reset();
        screader.reset();
        listidreader.reset();
    }

    public static void main(String[] args) {

        var work = new Payload.work_Request(2,new Payload.CheckerInfo("https/myrult/cours/checker.java","simu.jar"),new Payload.Range(0,500),500);
        var reader = new UniversalReader();
        var encoder = work.encode();
        reader.process(ByteBuffer.allocate(encoder.remaining()).put(encoder));
        System.out.println(reader.get());

        reader.reset();
        var work2 = new Payload.work_Request(2,new Payload.CheckerInfo("https/myrult/cours/checker.java","simu.jar"),new Payload.Range(0,500),500);
        var encoder2 = work2.encode();
        reader.process(ByteBuffer.allocate(encoder2.remaining()).put(encoder2));
        System.out.println(reader.get());

        reader.reset();

        var work3 = new Payload.work_Response(2,500);
        var encoder3 = work3.encode();
        reader.process(ByteBuffer.allocate(encoder3.remaining()).put(encoder3));
        System.out.println(reader.get());
        reader.reset();


        var work4 = new Payload.Work_Response_Result(2, new Payload.Response(34,(byte)3, "merci"));
        var encoder4 = work4.encode();
        reader.process(ByteBuffer.allocate(encoder4.remaining()).put(encoder4));
        System.out.println(reader.get());

       reader.reset();

        var work5 = new Payload.Connect(new InetSocketAddress(4444));
        var encoder5 = work5.encode();
        reader.process(ByteBuffer.allocate(encoder5.remaining()).put(encoder5));
        System.out.println(reader.get());
        reader.reset();


        var reco = new Payload.disconnecter(new InetSocketAddress("8.122.3.111", 7777), new InetSocketAddress("2.2.2.2", 7778));
        var encode = reco.encode();
        reader.process(ByteBuffer.allocate(encode.remaining()).put(encode));
        System.out.println(reader.get());
        reader.reset();


        /*
        var reco = new Payload.Deconnexion_REQUEST(List.of(new InetSocketAddress(7777), new InetSocketAddress(7778)));
        var encode = reco.encode();
        var reader = new UniversalReader();
        reader.process(ByteBuffer.allocate(encode.remaining()).put(encode));
        System.out.println(reader.get());



        var reco = new Payload.RECONNECT(new InetSocketAddress(3333),List.of(new InetSocketAddress(7777), new InetSocketAddress(7778)));
        var encode = reco.encode();
        var reader = new UniversalReader();
        reader.process(ByteBuffer.allocate(encode.remaining()).put(encode));
        System.out.println(reader.get());


        var reco = new Payload.work_Assignement(2, List.of(new Payload.Range(0,500), new Payload.Range(500, 1000)));
        var encode = reco.encode();
        var reader = new UniversalReader();
        reader.process(ByteBuffer.allocate(encode.remaining()).put(encode));
        System.out.println(reader.get());

        var work = new Payload.Connect_OK(new InetSocketAddress(3333), List.of(new InetSocketAddress(4444), new InetSocketAddress(3434)));
        var reader = new UniversalReader();
        var encoder = work.encode();
        reader.process(ByteBuffer.allocate(encoder.remaining()).put(encoder));
        System.out.println(reader.get());

        var work = new Payload.(new InetSocketAddress(3333), List.of(new InetSocketAddress(4444), new InetSocketAddress(3434)));
        var reader = new UniversalReader();
        var encoder = work.encode();
        reader.process(ByteBuffer.allocate(encoder.remaining()).put(encoder));
        System.out.println(reader.get());
*/

    }
}
