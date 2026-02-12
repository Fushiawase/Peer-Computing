package fr.uge.Reader;

import java.nio.ByteBuffer;

import fr.uge.Payload.Payload;
import fr.uge.Payload.Payload.Response;
import fr.uge.Reader.ByteReader;
import fr.uge.Reader.LongReader;
import fr.uge.Reader.Reader;
import fr.uge.Reader.StringReader;

public class ResponseReader implements Reader<Response>{
	private enum State {
		WAITING_VALUE, WAITING_CODE, WAITING_STRING, DONE
	}
	
	private State state = State.WAITING_VALUE;
	
	private final LongReader longReader = new LongReader();
	private final ByteReader byteReader = new ByteReader();
	private final StringReader stringReader = new StringReader();
	
	private long value;
	private byte code;
	private String result;
	
	private Response response = null;
	
	@Override
	public ProcessStatus process(ByteBuffer buffer) {
		switch(state) {
		case WAITING_VALUE:
			var status = longReader.process(buffer);
			if(status != ProcessStatus.DONE)
				return status;
			value = longReader.get();
			state = State.WAITING_CODE;
		case WAITING_CODE:
			var status2 = byteReader.process(buffer);
			if(status2 != ProcessStatus.DONE)
				return status2;
			code = byteReader.get();
			if(code == 0) {
				state = State.WAITING_STRING;
			}
			else {
				response = new Response(value, code);
				state = State.DONE;
				return ProcessStatus.DONE;
			}
		case WAITING_STRING:
			var status3 = stringReader.process(buffer);
			if(status3 != ProcessStatus.DONE)
				return status3;
			result = stringReader.get();
			response = new Response(value, code, result);
			state = State.DONE;
			return ProcessStatus.DONE;
		default:
			throw new IllegalStateException();
		}
	}

	@Override
	public Response get() {
		if(state != State.DONE)
			throw new IllegalStateException();
		return response;
	}

	@Override
	public void reset() {
		state = State.WAITING_VALUE;
		response = null;
		longReader.reset();
		byteReader.reset();
		stringReader.reset();
	}

}
