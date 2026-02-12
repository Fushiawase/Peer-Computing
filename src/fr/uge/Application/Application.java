package fr.uge.Application;

import fr.uge.Context.Context;
import fr.uge.Context.DaughterContext;
import fr.uge.Context.MotherContext;
import fr.uge.Payload.Payload;
import fr.uge.Reader.Message;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.nio.channels.*;
import java.util.*;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Predicate;
import java.util.logging.Level;
import java.util.logging.Logger;

import fr.uge.Enums.ApplicationType;
import fr.uge.Enums.Opcode;
import fr.uge.Trame.Trame;
import fr.uge.Trame.TrameBroadcast;
import fr.uge.Trame.TrameLocal;
import fr.uge.Trame.TrameTransfert;

public class Application {
    public final static int MIN_PORT_VALUE = 1_024;
    public final static int MAX_PORT_VALUE = 65_536;
    public final static int BUFFER_SIZE = 100_000;
    public final ApplicationType applicationType;

    private final Selector selector;
    private static final Logger logger = Logger.getLogger(Application.class.getName());
    private SocketChannel sc;
    private final ServerSocketChannel ssc;
    public InetSocketAddress serverAddress;
    Context serverConnection;
    public final InetSocketAddress localAddress;
    private final Thread console;
    private final ReentrantLock lock  = new ReentrantLock();
    private final ArrayDeque<Runnable> commands = new ArrayDeque<>();
    public final RoutingTable routingTable = new RoutingTable();
    public final ConnectionTable connectionTable = new ConnectionTable();

    public final ComputeUnit computeUnit = new ComputeUnit(this);
    public final ValuesUnit valuesUnit = new ValuesUnit(this);
    public final DeconnexionManager deconnexionManager = new DeconnexionManager(this);

    public Application(int port, InetSocketAddress serverAddress) throws IOException {
        selector = Selector.open();
        ssc = ServerSocketChannel.open();
        ssc.configureBlocking(false);
        localAddress = new InetSocketAddress("localhost", port);
        ssc.bind(localAddress);
        
        console = Thread.ofPlatform().unstarted(this::consoleRun);

        if((this.serverAddress = serverAddress) == null) {
            sc = null;
            applicationType = ApplicationType.ROOT;
        }
        else{
            sc = SocketChannel.open();
            sc.configureBlocking(false);
            applicationType = ApplicationType.CONNECTED;
        }
    }

    private void consoleRun() {
        try (var scanner = new Scanner(System.in)) {
            while (scanner.hasNextLine()) {
                var line = scanner.nextLine();
                var command = line.split(" ");
                switch(command[0]){
                    case "-B":
                        if(command.length < 2)
                            continue;
                        var trameB = new TrameBroadcast();
                        trameB.assignPayload(new Payload.MessagePayload(new Message(localAddress.toString(), command[1])));
                        sendCommand(() -> {
                            broadcast(trameB);
                        });
                        break;
                    case "-T":
                        if(command.length < 4)
                            continue;

                        var trameT = new TrameTransfert();
                        trameT.assignIdSrc(localAddress);
                        trameT.assignIdDst(new InetSocketAddress(command[1], Integer.parseInt(command[2])));
                        trameT.assignPayload(new Payload.MessagePayload(new Message(localAddress.toString(), command[3])));
                        sendCommand(() -> {
                            transfert(trameT);
                        });
                        break;
                    case "START":
                        if(command.length < 6)
                            continue;

                        var url = command[1];
                        var className = command[2];
                        var range = new Payload.Range(Long.parseLong(command[3]), Long.parseLong(command[4]));
                        var outFile = command[5];
                        valuesUnit.NewRequest(range, outFile, new Payload.CheckerInfo(url, className));
                        break;
                    case "DISCONNECT":
                        if(applicationType == ApplicationType.ROOT) {
                            System.out.println("Cannot disconnect");
                            continue;
                        }
                        deconnexionManager.disconnect();
                        var deconnectionRequest = new TrameLocal();
                        deconnectionRequest.assignPayload(new Payload.Deconnexion_REQUEST(getDirectDaughters()));
                        localToMother(deconnectionRequest);
                        break;
                    case "CU_STATE":
                        computeUnit.handlers.forEach(rht -> System.out.println(rht.available));
                }
            }
        }
    }

    public void newConnection(InetSocketAddress newCon, InetSocketAddress closestCon, Context context){
        Objects.requireNonNull(newCon);
        Objects.requireNonNull(closestCon);
        routingTable.addRoute(newCon, closestCon);
        if(context == null)
        	return;
        connectionTable.addContext(closestCon, context);
    }

    public void removeConnection(Predicate<InetSocketAddress> condition){
        routingTable.removeIf(condition);
        connectionTable.removeIf(condition);
    }
    
    public void sendCommand(Runnable command) {
        Objects.requireNonNull(command);
        lock.lock();
        try {
            commands.add(command);
            selector.wakeup();
		}finally {
            lock.unlock();
        }
    }

    /**
     * Processes the command from the BlockingQueue 
     */

    private void processCommands() {
        lock.lock();
        try {
            Runnable command;
            while((command = commands.poll()) != null){
                command.run();
            }
        } finally {
            lock.unlock();
        }
    }

    private void launchServer() throws IOException {
        ssc.register(selector, SelectionKey.OP_ACCEPT);
        console.start();
    }

    public void launchClient(boolean reconnect) throws IOException {
        if(reconnect) {
            sc = SocketChannel.open();
            sc.configureBlocking(false);
        }

        if(sc == null)
            return;

        var key = sc.register(selector, SelectionKey.OP_CONNECT);
        key.attach(new MotherContext(this, key, reconnect));
        sc.connect(serverAddress);
    }
    private void launch() throws IOException {
        launchClient(false);
        launchServer();

        while(!Thread.interrupted()){
        	//Helpers.printKeys(selector); // for debug

            //System.out.println("Starting select");
            try {
                selector.select(this::treatKey);
                processCommands();
            } catch (UncheckedIOException tunneled) {
                throw tunneled.getCause();
            }
            //System.out.println("Select finished");
        }
    }

    private void doAccept(SelectionKey key) throws IOException {
        ServerSocketChannel ssc = (ServerSocketChannel) key.channel();
        SocketChannel sc = ssc.accept();
        //((InetSocketAddress)sc.getRemoteAddress()).getAddress();
        if (sc == null)
            return;

        sc.configureBlocking(false);
        var newKey = sc.register(selector, SelectionKey.OP_READ);
        var context = new DaughterContext(this,newKey);
        newKey.attach(context);

        //context.sendIdsToChild(routingTable.connectedAddresses());
    }

    private void treatKey(SelectionKey key) {
        try {
            if (key.isValid() && key.isAcceptable()) {
                doAccept(key);
            }
        } catch (IOException ioe) {
            // lambda call in select requires to tunnel IOException
            throw new UncheckedIOException(ioe);
        }
        try {
            if (key.isValid() && key.isConnectable()) {
                var context = (MotherContext) key.attachment();
                serverConnection = context;
                context.doConnect();
            }
            //System.out.println("Before checking if writable");
            if (key.isValid() && key.isWritable()) {
                ((Context) key.attachment()).doWrite();
            }
            //System.out.println("Before checking if readable");
            if (key.isValid() && key.isReadable()) {
                ((Context) key.attachment()).doRead();
            }
            //System.out.println("After checking if readable");
        } catch (IOException ioe) {
            // lambda call in select requires to tunnel IOException
        	logger.log(Level.INFO, "Connection closed with client due to IOException", ioe);

        	((Context) key.attachment()).silentlyClose();
        }
    }

    public void broadcast(Trame trame) {
        Objects.requireNonNull(trame);
        var sender = trame.idSrc();
        trame.assignIdSrc(localAddress);
        for(var context : connectionTable.contexts()){
            if(connectionTable.getContext(sender) == context)
                continue;
            
            sendCommand(() -> context.queueTrame(trame));
        }
    }

    public void transfert(Trame trame){
        Objects.requireNonNull(trame);
        var dst = trame.idDst();
        if(dst.equals(localAddress))
            return;

        var closest = routingTable.getClosest(dst);
        sendCommand(() -> connectionTable.getContext(closest).queueTrame(trame));
    }

    public void localToMother(Trame trame){
        Objects.requireNonNull(trame);
        System.out.println("sending to : " + serverConnection);
        sendCommand(() -> serverConnection.queueTrame(trame));
    }

    public List<InetSocketAddress> getDirectDaughters(){
        var listDaughters = new ArrayList<InetSocketAddress>();
        routingTable.connectedAddresses().forEach(a -> {
            if(routingTable.getClosest(a) != a || connectionTable.getContext(a) == serverConnection)
                return;

            listDaughters.add(a);
        });
        return listDaughters;
    }

    public List<InetSocketAddress> getAllDaughters() {
        var listDaughters = new ArrayList<InetSocketAddress>();
        routingTable.connectedAddresses().forEach(a -> {
            if(connectionTable.getContext(routingTable.getClosest(a)) == serverConnection)
                return;

            listDaughters.add(a);
        });
        return listDaughters;
    }

    public void allSilentlyClose(){
        selector.keys().forEach(k -> {
            if(k.channel() == ssc)
                return;

            ((Context) k.attachment()).silentlyClose();
        });
    }

    public static void main(String[] args) throws IOException {
        if(args.length < 1) {
            System.out.println("Not enough arguments");
            return;
        }

        try {
            new Application(Integer.parseInt(args[0]), args.length < 3 ? null : new InetSocketAddress(args[1], Integer.parseInt(args[2]))).launch();
        } catch (IOException e) {
            throw new RuntimeException(e);
        };

        /*Thread.ofPlatform().start(() -> {
            try {
                new Application(new InetSocketAddress("localhost", 7777), null).launch();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        });
        new Application(new InetSocketAddress("localhost", 7778), new InetSocketAddress("localhost", 7777)).launch();
    */}
}
