package fr.uge.Trame;

import java.net.InetSocketAddress;
import java.nio.ByteBuffer;

import fr.uge.Enums.TransfertType;
import fr.uge.Payload.Payload;

public interface Trame {
	public TransfertType transfertType();

    public default void assignPayload(Payload payload) { throw new IllegalStateException("No need for payload"); }
    public Payload payload();

    public default void assignIdSrc(InetSocketAddress idSrc){ throw new IllegalStateException("No need for source"); }
    
    public default InetSocketAddress idSrc() {
    	throw new IllegalStateException("Source not given");
    }

    public default void assignIdDst(InetSocketAddress idDst){ throw new IllegalStateException("No need for destination"); }
    
    public default InetSocketAddress idDst() {
    	throw new IllegalStateException("Destination not given");
    }

    public ByteBuffer encode();
}
