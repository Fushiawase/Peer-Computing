package fr.uge.Reader;

import java.nio.ByteBuffer;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;



public class StringReader implements Reader<String> {
	
	  private enum State {
	        DONE, WAITING, ERROR, WAITING_SIZE, WAITING_MESSAGE
	    };

	    private State state = State.WAITING_SIZE;
	    private final ByteBuffer internalBuffer = ByteBuffer.allocate(1024); // write-mode
	    private int size;
	    private String text;
	    private final IntReader intReader = new IntReader();



	@Override
	public ProcessStatus process(ByteBuffer buffer) {
        int size = 0;
        switch(state) {
            case WAITING_SIZE:
                var status = intReader.process(buffer);
                if(status != ProcessStatus.DONE) {
                    return status;
                }
                size = intReader.get();
                if(size < 0 || size > 1024) {
                    state = State.ERROR;
                    return ProcessStatus.ERROR;
                }
                internalBuffer.limit(size);
                state = State.WAITING_MESSAGE;
            case WAITING_MESSAGE:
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
                    return ProcessStatus.REFILL;
                }
                internalBuffer.flip();
                text = StandardCharsets.UTF_8.decode(internalBuffer).toString();
                state = State.DONE;
                return ProcessStatus.DONE;
            default:
                throw new IllegalStateException();
        }

    }

	@Override
    public String get() {
        if (state != State.DONE) {
            throw new IllegalStateException();
        }
        return text;
    }

    @Override
    public void reset() {
        state = State.WAITING_SIZE;
        intReader.reset();
        internalBuffer.clear();
    }

}
