package fr.uge.Trame;

import java.nio.ByteBuffer;

import fr.uge.Enums.TransfertType;
import fr.uge.Payload.Payload;

public class TrameLocal implements Trame{
	private Payload payload;

	@Override
	public TransfertType transfertType() {
		return TransfertType.LOCAL;
	}

	@Override
	public Payload payload() {
		// TODO Auto-generated method stub
		return payload;
	}
	
	@Override
	public void assignPayload(Payload payload) {
		this.payload = payload;
	}

	@Override
	public ByteBuffer encode() {
		var payloadBuf = payload().encode();
		var buffer = ByteBuffer.allocate(2 + payloadBuf.remaining());
		return buffer.put(transfertType().getTransfert())
				.put(payload().opcode().getOpcode())
				.put(payloadBuf).flip();
	}

}
