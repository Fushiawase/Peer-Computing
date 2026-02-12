package fr.uge.Trame;

import java.net.InetSocketAddress;
import java.nio.ByteBuffer;

import fr.uge.Enums.TransfertType;
import fr.uge.Payload.Payload;

public class TrameBroadcast implements Trame{
	public InetSocketAddress idSrc;
	private Payload payload;

	@Override
	public void assignIdSrc(InetSocketAddress idSrc) {
		this.idSrc = idSrc;
	}

	@Override
	public void assignPayload(Payload payload) {
		this.payload = payload;
	}

	@Override
	public TransfertType transfertType() {
		return TransfertType.BROADCAST;
	}

	@Override
	public Payload payload() {
		return payload;
	}
	
	@Override
	public InetSocketAddress idSrc() {
		return idSrc;
	}

	@Override
	public ByteBuffer encode() {
		var idSrcBuf = Payload.encodeInetSocketAddress(idSrc());
		var payloadBuf = payload().encode();

		var buffer = ByteBuffer.allocate(2 + idSrcBuf.remaining() + payloadBuf.remaining());
		return buffer.put(transfertType().getTransfert())
				.put(payload().opcode().getOpcode())
				.put(idSrcBuf)
				.put(payloadBuf).flip();
	}
}
