package fr.uge.Reader;

import java.nio.ByteBuffer;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

public class MessageReader implements Reader<Message> {
	
	   enum State {
	        DONE, WAITING_LOG, WAITING_MESSAGE,
	    };
		private static final Charset UTF8 = StandardCharsets.UTF_8;
	    private State state = State.WAITING_LOG;
	    private final ByteBuffer internalBuffer = ByteBuffer.allocate(2048); // write-mode
	    private String text;
	    private String login;
	    private StringReader stringread = new StringReader();
	    private StringReader stringread2 = new StringReader();



	@Override
	public ProcessStatus process(ByteBuffer buffer) {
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
		switch(state) {
			case WAITING_LOG:
				var status1 = stringread.process(internalBuffer);
				if(status1 != ProcessStatus.DONE) {
					return status1;
				}
				login = stringread.get();
				state = State.WAITING_MESSAGE;
			case WAITING_MESSAGE:
				var status2 = stringread2.process(internalBuffer);
				if(status2 != ProcessStatus.DONE) {
					return status2;
				}
				state = State.DONE;
				text = stringread2.get();	
				return ProcessStatus.DONE;
			default:
	            throw new IllegalStateException();
		}
		
	}

	@Override
    public Message get() {
        if (state != State.DONE) {
            throw new IllegalStateException();
        }
        return new Message(login, text);
    }

    @Override
    public void reset() {
        state = State.WAITING_LOG;
        stringread.reset();
        stringread2.reset();
        internalBuffer.clear();
    }
    
}
