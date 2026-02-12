package fr.uge.Reader;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.nio.ByteBuffer;

public class IpReader implements Reader<InetAddress>{
    private enum State{
        WAITING_ADDRESS_TYPE, WAITING_BYTES, DONE
    }

    private final static byte BYTE_4 = (byte) 4;
    private final static byte BYTE_6 = (byte) 6;

    private State state = State.WAITING_ADDRESS_TYPE;

    private InetAddress address = null;
    private ByteBuffer internalBuffer = null;
    private ByteReader byteReader = new ByteReader();

    @Override
    public ProcessStatus process(ByteBuffer buffer) {
        switch(state){
            case WAITING_ADDRESS_TYPE:
                var status = byteReader.process(buffer);
                if(status != ProcessStatus.DONE)
                    return status;
                var type = byteReader.get();
                //System.out.println(type);
                internalBuffer = switch(type){
                    case BYTE_4 -> ByteBuffer.allocate(4);
                    case BYTE_6 -> ByteBuffer.allocate(16);
                    default -> throw new IllegalStateException("Wrong address type");
                };
                state = State.WAITING_BYTES;
            case WAITING_BYTES:
                buffer.flip();
                try {
                    if (buffer.remaining() <= internalBuffer.remaining()) {
                        internalBuffer.put(buffer);
                    } else {
                        var oldLimit = buffer.limit();
                        buffer.limit(internalBuffer.remaining());
                        internalBuffer.put(buffer);
                        buffer.limit(oldLimit);
                    }
                } finally {
                    buffer.compact();
                }
                if (internalBuffer.hasRemaining()) {
                    return Reader.ProcessStatus.REFILL;
                }
                state = State.DONE;
                internalBuffer.flip();
                try {
                    address = InetAddress.getByAddress(internalBuffer.array());
                } catch (UnknownHostException e) {
                    throw new RuntimeException(e);
                }
                return Reader.ProcessStatus.DONE;
        }
        return ProcessStatus.ERROR;
    }

    @Override
    public InetAddress get() {
        if (state != State.DONE) {
            throw new IllegalStateException();
        }
        return address;
    }

    @Override
    public void reset() {
        state = State.WAITING_ADDRESS_TYPE;
        address = null;
        internalBuffer = null;
        byteReader.reset();
    }
}
