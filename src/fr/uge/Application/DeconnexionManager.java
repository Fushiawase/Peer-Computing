package fr.uge.Application;

import fr.uge.Context.Context;
import fr.uge.Payload.Payload;
import fr.uge.Trame.TrameBroadcast;
import fr.uge.Trame.TrameLocal;

import java.net.InetSocketAddress;
import java.util.ArrayDeque;
import java.util.List;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

public class DeconnexionManager {
    private class DeconnexionHandler{
        private final DeconnexionManager manager;
        private final Context toDisconnect;
        private final ArrayDeque<InetSocketAddress> toReconnect = new ArrayDeque<>();

        private DeconnexionHandler(Context toDisconnect, List<InetSocketAddress> toReconnect, DeconnexionManager manager){
            this.toDisconnect = toDisconnect;
            this.toReconnect.addAll(toReconnect);
            this.manager = manager;

            if(toReconnect.isEmpty())
                onAllReconnected();
        }

        private void newReconnection(InetSocketAddress reconnection){
            System.out.println("new connection : " + reconnection);
            toReconnect.remove(reconnection);
            if(toReconnect.isEmpty())
                onAllReconnected();
        }

        private void onAllReconnected(){
            var disconnected = new TrameBroadcast();
            disconnected.assignIdSrc(application.localAddress);
            var disconnectedAddress = application.connectionTable.getAdress(toDisconnect);
            disconnected.assignPayload(new Payload.disconnecter(application.localAddress, disconnectedAddress));
            application.broadcast(disconnected);

            application.removeConnection(disconnectedAddress::equals);
            daughterFinishedDisconnecting();
        }
    }
    public volatile boolean isDisconnecting;
    private boolean daughtersDisconnecting;
    private final ArrayDeque<DeconnexionHandler> queueDisconnect = new ArrayDeque<>();
    private DeconnexionHandler treatedDeconnexion;
    private final ReentrantLock lock = new ReentrantLock();
    private final Condition condition = lock.newCondition();

    private final Application application;

    public DeconnexionManager(Application application){
        this.application = application;
    }

    private void daughterFinishedDisconnecting(){
        lock.lock();
        try{
            daughtersDisconnecting = false;
            treatDisconnectingQueue();
            condition.signalAll();
        } finally {
            lock.unlock();
        }
    }

    public void queueDisconnect(Context toDisconnect, List<InetSocketAddress> toReconnect){
        lock.lock();
        try{
            queueDisconnect.add(new DeconnexionHandler(toDisconnect, toReconnect, this));
            treatDisconnectingQueue();
        } finally {
            lock.unlock();
        }
    }

    public void newReconnection(InetSocketAddress reconnection){
        if(treatedDeconnexion == null)
            return;

        treatedDeconnexion.newReconnection(reconnection);
    }

    private void treatDisconnectingQueue(){
        lock.lock();
        try{
            if(queueDisconnect.isEmpty() || daughtersDisconnecting)
                return;

            System.out.println("On traite la deco");

            treatedDeconnexion = queueDisconnect.pop();
            var deconnexionGranted = new TrameLocal();
            deconnexionGranted.assignPayload(new Payload.deconnexion_Granted());
            application.sendCommand(() -> treatedDeconnexion.toDisconnect.queueTrame(deconnexionGranted));
            daughtersDisconnecting = true;
        } finally {
            lock.unlock();
        }
    }

    private void waitForDaughters(){
        lock.lock();
        try{
            while (daughtersDisconnecting)
                condition.wait();
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        } finally {
            lock.unlock();
        }
    }

    public void disconnect(){
        lock.lock();
        try{
            waitForDaughters();
            isDisconnecting = true;
        } finally {
            lock.unlock();
        }
    }
}
