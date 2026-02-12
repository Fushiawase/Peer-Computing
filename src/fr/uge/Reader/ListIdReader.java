package fr.uge.Reader;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

public class ListIdReader implements Reader<List<InetSocketAddress>> {
    private enum State{
        WAITING_NUMBER, WAITING_LIST, DONE, ERROR
    }

    private State state = State.WAITING_NUMBER;

    private final ArrayList<InetSocketAddress> addressArrayList = new ArrayList<>();
    private final SocketReader socketreader = new SocketReader();
    private final IntReader intReader = new IntReader();
    private int size;

    @Override
    public ProcessStatus process(ByteBuffer buffer) {
        switch (state){
            case WAITING_NUMBER :
                var status = intReader.process(buffer);
                if(status != ProcessStatus.DONE){
                    return status;
                }
                size = intReader.get();
                state = State.WAITING_LIST;
            case WAITING_LIST:
            	while(size > 0) {
            		var status2 = socketreader.process(buffer);
                    if(status2 != ProcessStatus.DONE)
                        return status2;

                    addressArrayList.add(socketreader.get());
                    size--;
                    socketreader.reset();
            	}
                state = State.DONE;
                return ProcessStatus.DONE;
            default:
                throw new IllegalStateException();
        }
    }

    @Override
    public List<InetSocketAddress> get() {
        if(state != State.DONE){
            throw new IllegalStateException();
        }
        return addressArrayList;
    }

    @Override
    public void reset() {
        state = State.WAITING_NUMBER;
        socketreader.reset();
        intReader.reset();
        addressArrayList.clear();
    }
}
