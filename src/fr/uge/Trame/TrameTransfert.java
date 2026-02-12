package fr.uge.Trame;

import java.net.InetSocketAddress;
import java.nio.ByteBuffer;

import fr.uge.Enums.TransfertType;
import fr.uge.Payload.Payload;

public class TrameTransfert  implements Trame{
	private InetSocketAddress idSrc;
	private InetSocketAddress idDst;
	private Payload payload;
	
	@Override
	public TransfertType transfertType() {
		return TransfertType.TRANSFERT;
	}

	@Override
	public void assignPayload(Payload payload) { this.payload = payload; }

	@Override
	public Payload payload() {
		return payload;
	}

	@Override
	public void assignIdSrc(InetSocketAddress idSrc) { this.idSrc = idSrc; }

	public void assignIdDst(InetSocketAddress idDst) { this.idDst = idDst; }

	@Override
	public InetSocketAddress idSrc() { return idSrc; }
	@Override
	public InetSocketAddress idDst() {
		return idDst;
	}

	@Override
	public ByteBuffer encode() {
		var idSrcBuf = Payload.encodeInetSocketAddress(idSrc);
		var idDstBuf = Payload.encodeInetSocketAddress(idDst);
		var payloadBuf = payload.encode();

		var buffer = ByteBuffer.allocate(2 + idSrcBuf.remaining() + idDstBuf.remaining() + payloadBuf.remaining());
		return buffer.put(transfertType().getTransfert())
				.put(payload.opcode().getOpcode())
				.put(idSrcBuf)
				.put(idDstBuf)
				.put(payloadBuf).flip();
	}

}
