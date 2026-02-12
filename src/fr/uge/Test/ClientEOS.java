package fr.uge.Test;

import fr.uge.Reader.IpReader;
import fr.uge.Reader.ListIdReader;
import fr.uge.Reader.SocketReader;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.SocketChannel;
import java.nio.charset.Charset;
import java.util.logging.Logger;

public class ClientEOS {

    public static final Charset UTF8_CHARSET = Charset.forName("UTF-8");
    public static final int BUFFER_SIZE = 1024;
    public static final Logger logger = Logger.getLogger(ClientEOS.class.getName());

    /**
     * This method: 
     * - connect to server 
     * - writes the bytes corresponding to request in UTF8 
     * - closes the write-channel to the server 
     * - stores the bufferSize first bytes of server response 
     * - return the corresponding string in UTF8
     *
     * @param request
     * @param server
     * @param bufferSize
     * @return the UTF8 string corresponding to bufferSize first bytes of server
     *         response
     * @throws IOException
     */

    public static String getFixedSizeResponse(String request, SocketAddress server, int bufferSize) throws IOException {
    	SocketChannel sc = SocketChannel.open();
    	sc.connect(server);

    	sc.write(UTF8_CHARSET.encode(request));
    	sc.shutdownOutput();
    	
    	ByteBuffer byteBuffer2 = ByteBuffer.allocateDirect(bufferSize);
    	
    	if(!readFully(sc, byteBuffer2)) {
    		return null;
    	}
    	byteBuffer2.flip();
    	
	
    	return UTF8_CHARSET.decode(byteBuffer2).toString();
    }
    
    public static  ByteBuffer copy(ByteBuffer byBuffer) {
    	ByteBuffer newBuffer = ByteBuffer.allocate(byBuffer.capacity() * 2);
    	newBuffer.put(byBuffer);
    	return newBuffer;
    }

    /**
     * This method: 
     * - connect to server 
     * - writes the bytes corresponding to request in UTF8 
     * - closes the write-channel to the server 
     * - reads and stores all bytes from server until read-channel is closed 
     * - return the corresponding string in UTF8
     *
     * @param request
     * @param server
     * @return the UTF8 string corresponding the full response of the server
     * @throws IOException
     */

    public static String getUnboundedResponse(String request, SocketAddress server) throws IOException {
    	SocketChannel sc = SocketChannel.open();
    	sc.connect(server);
    	sc.write(UTF8_CHARSET.encode(request));
    	sc.shutdownOutput();
    	ByteBuffer byteBuffer = ByteBuffer.allocateDirect(BUFFER_SIZE);
    	while(readFully(sc, byteBuffer)) {
    		if(!byteBuffer.hasRemaining()) {
    			byteBuffer =  ClientEOS.copy(byteBuffer);
    		}

    	}
    	byteBuffer.flip();
    	return UTF8_CHARSET.decode(byteBuffer).toString();
    }

    /**
     * Fill the workspace of the Bytebuffer with bytes read from sc.
     *
     * @param sc
     * @param buffer
     * @return false if read returned -1 at some point and true otherwise
     * @throws IOException
     */
    static boolean readFully(SocketChannel sc, ByteBuffer buffer) throws IOException {
    	var read = sc.read(buffer);
    	  if (read == -1){
      	    System.out.println("Connection closed for reading");
      	    return false;
      	  } else {
      	    System.out.println("Read "+ read +" bytes"); 
        	return true;
      	  } 	
    }

    public static void main(String[] args) throws IOException {
    	var buffer = ByteBuffer.allocate(5);
		buffer.put((byte)4);
		buffer.put((byte)142);
		buffer.put((byte)250);
		buffer.put((byte)179);
		buffer.put((byte)67);
		
		var buffer2 = ByteBuffer.allocate(5 + Integer.BYTES);
		buffer2.put((byte)4);
		buffer2.put((byte)142);
		buffer2.put((byte)251);
		buffer2.put((byte)179);
		buffer2.put((byte)67);
		
    	var ipreader = new IpReader();
    	ipreader.process(buffer);
    	System.out.println(ipreader.get());
    	ipreader.reset();
    	ipreader.process(buffer2);
    	System.out.println(ipreader.get());

    	
    	/*var buffer = ByteBuffer.allocate(5 + Integer.BYTES);
		buffer.put((byte)4);
		buffer.put((byte)142);
		buffer.put((byte)250);
		buffer.put((byte)179);
		buffer.put((byte)67);
		buffer.putInt(80);
		
		var buffer2 = ByteBuffer.allocate(5 + Integer.BYTES);
		buffer2.put((byte)4);
		buffer2.put((byte)142);
		buffer2.put((byte)251);
		buffer2.put((byte)179);
		buffer2.put((byte)67);
		buffer2.putInt(80);

		var socketReader = new SocketReader();
		socketReader.process(buffer);
		System.out.println(socketReader.get());
		socketReader.reset();
		socketReader.process(buffer2);
		System.out.println(socketReader.get());*/
		
        /*var google = socketReader.get();
		//System.out.println(google.getAddress());
        //System.out.println(getFixedSizeResponse("GET / HTTP/1.1\r\nHost: www.google.fr\r\n\r\n", google, 512));
        System.out.println(getUnboundedResponse("GET / HTTP/1.1\r\nHost: www.google.fr\r\n\r\n", google));*/

		// test pour ListidReader

		/*var listid = new ListIdReader();

		ByteBuffer bb = ByteBuffer.allocate(1000);
		bb.putInt(3);
		var buffer = ByteBuffer.allocate(5 + Integer.BYTES);
		buffer.put((byte)4).put((byte)133).put((byte)150).put((byte)139).put((byte)67);
		buffer.putInt(81);buffer.flip();

		var buffer2 = ByteBuffer.allocate(5 + Integer.BYTES);
		buffer2.put((byte)4).put((byte)132).put((byte)250).put((byte)12).put((byte)7);
		buffer2.putInt(89);
		buffer2.flip();

		var buffer3 = ByteBuffer.allocate(5 + Integer.BYTES);
		buffer3.put((byte)4).put((byte)142).put((byte)250).put((byte)179).put((byte)67);
		buffer3.putInt(80);
		buffer3.flip();

		bb.put(buffer).put(buffer2).put(buffer3);
		var status = listid.process(bb);
		System.out.println(listid.get());
		listid.reset();
		
		buffer.clear();
		buffer2.clear();
		buffer3.clear();
		
		bb.putInt(3);
		buffer.put((byte)4).put((byte)134).put((byte)150).put((byte)139).put((byte)67);
		buffer.putInt(81);buffer.flip();

		buffer2.put((byte)4).put((byte)132).put((byte)251).put((byte)12).put((byte)7);
		buffer2.putInt(89);
		buffer2.flip();

		buffer3.put((byte)4).put((byte)142).put((byte)250).put((byte)172).put((byte)67);
		buffer3.putInt(80);
		buffer3.flip();

		bb.put(buffer).put(buffer2).put(buffer3);
		var status2 = listid.process(bb);
		System.out.println(listid.get());*/
    }

}