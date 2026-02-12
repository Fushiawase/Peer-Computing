package fr.uge.Reader;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.nio.ByteBuffer;

public class SocketReader implements Reader<InetSocketAddress>{
    private enum State{
        WAITING_IP_ADDRESS, WAITING_PORT, DONE, ERROR
    }

    private State state = State.WAITING_IP_ADDRESS;

    private InetSocketAddress socketAddress = null;
    private IpReader ipReader = new IpReader();
    private IntReader intReader = new IntReader();

    private InetAddress ipAddress = null;
    private int port = -1;

    @Override
    public ProcessStatus process(ByteBuffer buffer) {
        switch(state){
            case WAITING_IP_ADDRESS:
                var status = ipReader.process(buffer);
                if(status != ProcessStatus.DONE)
                    return status;
                ipAddress = ipReader.get();
                state = State.WAITING_PORT;
            case WAITING_PORT:
                var status2 = intReader.process(buffer);
                if(status2 != ProcessStatus.DONE)
                    return status2;
                port = intReader.get();
                if(port < 0 || port > 65_535){
                    state = State.ERROR;
                    return ProcessStatus.ERROR;
                }
                socketAddress = new InetSocketAddress(ipAddress, port);
                state = State.DONE;
                return ProcessStatus.DONE;
            default:
                state = State.ERROR;
                throw new IllegalStateException();
        }
    }

    @Override
    public InetSocketAddress get() {
        if (state != State.DONE) {
            throw new IllegalStateException();
        }
        return socketAddress;
    }

    @Override
    public void reset() {
        state = State.WAITING_IP_ADDRESS;
        socketAddress = null;
        ipReader.reset();
        intReader.reset();
        ipAddress = null;
        port = -1;
    }
}
