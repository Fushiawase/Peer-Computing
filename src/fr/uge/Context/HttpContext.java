package fr.uge.Context;

import fr.uge.Application.Application;
import fr.uge.HTTPNonBloquant.HTTPException;
import fr.uge.HTTPNonBloquant.HTTPHeader;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.SelectionKey;
import java.nio.channels.SocketChannel;
import java.nio.charset.Charset;
import java.util.HashMap;

public final class HttpContext extends Context {

    static char CR = '\r';
    static char LF = '\n';
    private final Charset ASCII_CHARSET = Charset.forName("ASCII");
    private final ByteBuffer buffer = ByteBuffer.allocate(2048);
    private final SocketChannel socketChannel;

    private final String jar;

    public HttpContext(Application application, SelectionKey key,String jar) throws IOException {
        super(application, key);
        socketChannel = SocketChannel.open();
        socketChannel.connect(new InetSocketAddress(jar, 80));
        this.jar = jar;

        while (!socketChannel.finishConnect()) {
            // Attends que la connexion soit établie
        }
    }


    public void sendRequestGet() throws IOException {
        var request = "GET / HTTP/1.1\r\n" + "Host: "+jar+"\r\n" + "\r\n";
        var sendbuffer = ByteBuffer.allocate(ASCII_CHARSET.encode(request).remaining()).put(ASCII_CHARSET.encode(request));
        while(!sendbuffer.hasRemaining()){
            sc.write(sendbuffer);
        }
    }


    private void full() throws HTTPException, IOException {
        if (!buffer.hasRemaining()) {
            buffer.clear();
            if (sc.read(buffer) == -1) {
                throw new HTTPException();
            }
            buffer.flip();
        }
    }

    public String readLineCRLF() throws IOException {
        var builder = new StringBuilder();
        char CR = '\r';
        char LF = '\n';
        if (buffer.hasRemaining()) {
            sc.read(buffer);
        }
        if (buffer.position() != 0) {
            buffer.flip();
        }
        while (true) {
            full();
            byte b = buffer.get();
            if ((char) b == CR) {
                full();
                b = buffer.get();
                if ((char) b == LF) {
                    buffer.compact();
                    return builder.toString();
                }
                else {
                    builder.append(CR);
                    builder.append((char) b);
                }
            }
            else {
                builder.append((char) b);
            }
        }
    }

    public HTTPHeader readHeader() throws IOException, HTTPException {
        HashMap<String, String> httpMap = new HashMap<>();
        String line;
        while (!(line = readLineCRLF()).isEmpty()) {
            String[] lst = line.split(": ");
            httpMap.merge(lst[0], lst[1], (v1, v2) -> v1 + ", " + v2);
        }
        return HTTPHeader.create(readLineCRLF(), httpMap);
    }
    public ByteBuffer readBytes(int size) throws IOException {
        if (buffer.hasRemaining()) {
            sc.read(buffer);
        }
        if (buffer.position() != 0) {
            buffer.flip();
        }
        var buffer1 = ByteBuffer.allocate(size);
        while (buffer1.hasRemaining()) {
            buffer1.put(buffer.get());
        }
        buffer.compact();
        return buffer1;
    }



}
