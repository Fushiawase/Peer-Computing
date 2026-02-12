package fr.uge.Context;

import fr.uge.Application.Application;
import fr.uge.Enums.Opcode;
import fr.uge.Payload.Payload;
import fr.uge.Trame.Trame;
import fr.uge.Trame.TrameBroadcast;
import fr.uge.Trame.TrameLocal;

import java.nio.channels.SelectionKey;
import java.util.ArrayList;
import java.util.Objects;

public final class DaughterContext extends Context{
    public DaughterContext(Application application, SelectionKey key){
        super(application, key);
        mask.setAccept(Opcode.CONNECT, Opcode.RECONNECT);
    }

    @Override
    public void treatTrame(Trame trame){
        Objects.requireNonNull(trame);
        switch(trame.payload().opcode()) {
            case CONNECT -> {
                var address = ((Payload.Connect)trame.payload()).inetSocketAddress();
                if(!application.deconnexionManager.isDisconnecting){
                    var connect_ok = new TrameLocal();
                    var payload = new Payload.Connect_OK(application.localAddress, application.routingTable.connectedAddresses());
                    connect_ok.assignPayload(payload);
                    application.sendCommand(() -> {
                        queueTrame(connect_ok);
                        var add_node = new TrameBroadcast();
                        add_node.assignIdSrc(address);
                        add_node.assignPayload(new Payload.AddNode(address));
                        application.broadcast(add_node);
                    });
                    application.newConnection(address, address, this);
                    mask.setAllAccept();
                }
                else{
                    var connect_ko = new TrameLocal();
                    connect_ko.assignPayload(new Payload.Connect_KO());
                    application.sendCommand(() -> queueTrame(connect_ko));
                }
            }
            case RECONNECT -> {
                var reconnect = (Payload.RECONNECT) trame.payload();
                var newId = reconnect.id();
                application.newConnection(newId, newId, this);
                reconnect.listDescendant().forEach(a -> {
                    if(a == newId)
                        return;

                    application.newConnection(a, newId, null);
                });
                mask.setAllAccept();
                application.deconnexionManager.newReconnection(newId);
                var connectOk = new TrameLocal();
                connectOk.assignPayload(new Payload.Connect_OK(application.localAddress, new ArrayList<>()));
                application.sendCommand(() -> queueTrame(connectOk));
            }
            case DECONNEXION_REQUEST -> {
                System.out.println("received a deco request");
                if(!application.deconnexionManager.isDisconnecting){
                    var deconnexionRequest = (Payload.Deconnexion_REQUEST) trame.payload();
                    application.deconnexionManager.queueDisconnect(this, deconnexionRequest.addressList());
                }
                else{
                    var deconnexionDenied = new TrameLocal();
                    deconnexionDenied.assignPayload(new Payload.deconnexion_Denie());
                    application.sendCommand(() -> queueTrame(deconnexionDenied));
                }
            }
            default -> super.treatTrame(trame);
        }
    }
}
