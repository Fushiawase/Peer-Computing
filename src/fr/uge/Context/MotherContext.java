package fr.uge.Context;

import fr.uge.Application.Application;
import fr.uge.Enums.Opcode;
import fr.uge.Payload.Payload;
import fr.uge.Trame.Trame;
import fr.uge.Trame.TrameLocal;

import java.io.IOException;
import java.nio.channels.SelectionKey;
import java.util.Objects;

public final class MotherContext extends Context{
    private boolean reconnect;

    public MotherContext(Application application, SelectionKey key, boolean reconnect){
        super(application, key);
        this.reconnect = reconnect;
    }

    public MotherContext(Application application, SelectionKey key){
        this(application, key, false);
    }

    public void doConnect() throws IOException {
        if(!sc.finishConnect())
            return;

        if(!reconnect){
            var connect = new TrameLocal();
            connect.assignPayload(new Payload.Connect(application.localAddress));
            queueTrame(connect);
            key.interestOps(SelectionKey.OP_WRITE);
            mask.setAccept(Opcode.CONNECT_OK, Opcode.CONNECT_KO);
        }
        else{
            var reconnect = new TrameLocal();
            reconnect.assignPayload(new Payload.RECONNECT(application.localAddress, application.getAllDaughters()));
            queueTrame(reconnect);
            key.interestOps(SelectionKey.OP_WRITE | SelectionKey.OP_READ);
            mask.setAllAccept();
        }
    }

    @Override
    public void treatTrame(Trame trame){
        Objects.requireNonNull(trame);
        switch(trame.payload().opcode()) {
            case CONNECT_OK -> {
                var connect_ok = (Payload.Connect_OK) trame.payload();
                var mother_address = connect_ok.inetSocketAddress();
                application.newConnection(mother_address, mother_address, this);
                connect_ok.addressList().stream().forEach(isa -> application.newConnection(isa, mother_address, null));
                mask.setAllAccept();
            }
            case CONNECT_KO -> {
                throw new RuntimeException("Targeted application is disconnecting");
            }
            case DECONNEXION_DENIED -> {
                System.out.println("Deconnexion denied, try again later");
            }
            case DECONNEXION_GRANTED -> {
                System.out.println("received a granted");
                var listDaughters = application.getDirectDaughters();
                System.out.println(listDaughters);
                var pleaseReconnect = new TrameLocal();
                pleaseReconnect.assignPayload(new Payload.please_RECONNECT(application.serverAddress));
                listDaughters.forEach(a -> {
                    application.sendCommand(() -> application.connectionTable.getContext(a).queueTrame(pleaseReconnect));
                });
            }
            case PLEASE_RECONNECT -> {
                System.out.println("received please");
                var pleaseReconnect = (Payload.please_RECONNECT) trame.payload();
                try {
                    application.serverAddress = pleaseReconnect.mother();
                    application.launchClient(true);
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }
            default -> super.treatTrame(trame);
        }
    }
}
