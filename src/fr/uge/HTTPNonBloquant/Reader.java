package fr.uge.HTTPNonBloquant;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.SocketChannel;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

public class Reader {

    private final Charset ASCII_CHARSET = Charset.forName("ASCII");
    private final SocketChannel sc;
    private final byte BACK_R = (byte) '\r';
    private final byte BACK_N = (byte) '\n';
    private char last_last;
    private final ByteBuffer buffer = ByteBuffer.allocate(1024);
    public Reader(SocketChannel sc) {
        this.sc = sc;
    }

    public String readLineCRLF() throws IOException {
        while(sc.read(buffer) != -1) {
            buffer.flip();
            var tmp = "";
            var res = "";
            while(buffer.hasRemaining()) {
                var cara = (char) buffer.get();
                if(cara == '\r' ){
                    tmp += 'r';
                }
                else if (cara == '\n') {
                    tmp += 'n';
                }
                else if(tmp.length() > 0 && (cara != '\r' || cara != '\n')) {
                    tmp = "";
                    res += cara;
                }
                else {
                    res+=cara;
                }
                if(tmp == "rn") {
                    buffer.compact();
                    return res.replace("rn", "");
                }
            }
        }
        return null;
    }

    public static void main(String[] args) throws IOException {

        var charsetASCII = StandardCharsets.US_ASCII;
        var request = "GET / HTTP/1.1\r\n" + "Host: www.w3.org\r\n" + "\r\n";
        var sc = SocketChannel.open();
        sc.configureBlocking(false);
        sc.connect(new InetSocketAddress("www.w3.org", 80));
        var requete = charsetASCII.encode(request);
        while(requete.position() < requete.limit()){
            requete.flip();
            sc.write(requete);
            System.out.println(requete);

        }
        System.out.println(requete);

        var buffer = ByteBuffer.allocate(50);
        var reader = new Reader(sc);
        System.out.println(reader.readLineCRLF());
        System.out.println(reader.readLineCRLF());
        System.out.println(reader.readLineCRLF());
        sc.close();
    }
}


