package fr.uge.Reader;

import java.nio.ByteBuffer;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

import fr.uge.Enums.Opcode;
import fr.uge.Enums.TransfertType;
import fr.uge.Payload.Payload;
import fr.uge.Reader.payload.*;
import fr.uge.Trame.Trame;
import fr.uge.Trame.TrameBroadcast;
import fr.uge.Trame.TrameLocal;
import fr.uge.Trame.TrameTransfert;

public class TrameReader implements Reader<Trame> {
	private enum State{
		WAITING_TRANSFERT, WAITING_PAYLOAD_TYPE, WAITING_PAYLOAD, DONE,
		WAITING_SRC_THEN_DST, WAITING_DST_AFTER_SRC,
		WAITING_SRC_ONLY
	}
    private State state = State.WAITING_TRANSFERT;
	private State queueState; // write-mode
    private ByteReader bytereader = new ByteReader();
	private SocketReader socketReader = new SocketReader();
	private Reader<Payload> payloadReader = null;

	private Trame trame = null;

	@Override
	public ProcessStatus process(ByteBuffer buffer) {
        if(state == State.WAITING_TRANSFERT) {
			var status = bytereader.process(buffer);
			if (status != ProcessStatus.DONE) {
				return status;
			}
			trame = getTrameAndSetQueueState(bytereader.get());
			state = State.WAITING_PAYLOAD_TYPE;
			bytereader.reset();
		}
		if(state == State.WAITING_PAYLOAD_TYPE) {
			var status1 = bytereader.process(buffer);
			if (status1 != ProcessStatus.DONE) {
				return status1;
			}
			payloadReader = getPayloadReader(bytereader.get());
			state = queueState;
		}
		if(state == State.WAITING_SRC_ONLY || state == State.WAITING_SRC_THEN_DST) {
			var status2 = socketReader.process(buffer);
			if (status2 != ProcessStatus.DONE)
				return status2;
			trame.assignIdSrc(socketReader.get());
			state = state == State.WAITING_SRC_ONLY ? State.WAITING_PAYLOAD : State.WAITING_DST_AFTER_SRC;
		}
		if(state == State.WAITING_DST_AFTER_SRC) {
			socketReader.reset();
			var status3 = socketReader.process(buffer);
			if(status3 != ProcessStatus.DONE)
				return status3;
			trame.assignIdDst(socketReader.get());
			state = State.WAITING_PAYLOAD;
		}
		if(state == State.WAITING_PAYLOAD){
			var status4 = payloadReader.process(buffer);
			if(status4 != ProcessStatus.DONE)
				return status4;

			trame.assignPayload(payloadReader.get());
			state = State.DONE;
			return ProcessStatus.DONE;
		}
		throw new IllegalStateException();
	}

	@Override
	public Trame get() {
		if(state != State.DONE)
			throw new IllegalStateException();
		return trame;
	}

	@Override
	public void reset() {
		state = State.WAITING_TRANSFERT;
        bytereader.reset();
        socketReader.reset();
		payloadReader = null;
		trame = null;
	}

	private Trame getTrameAndSetQueueState(byte by){
		System.out.println(by);
		if(by == TransfertType.LOCAL.getTransfert()) {
			queueState = State.WAITING_PAYLOAD;
			return new TrameLocal(); //TODO
		}
		if(by == TransfertType.BROADCAST.getTransfert()) {
			queueState = State.WAITING_SRC_ONLY;
			return new TrameBroadcast();
		}
		if(by == TransfertType.TRANSFERT.getTransfert()) {
			queueState = State.WAITING_SRC_THEN_DST;
			return new TrameTransfert(); //TODO
		}
		if(by == TransfertType.TO_ROOT.getTransfert()) {
			return null; //TODO
		}
		throw new IllegalArgumentException();
	}

	private Reader<Payload> getPayloadReader(byte by) {
		return new UniversalReader();
	}
}
