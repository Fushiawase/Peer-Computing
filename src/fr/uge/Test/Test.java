package fr.uge.Test;

import fr.uge.Application.ValuesUnit;
import fr.uge.Enums.Opcode;
import fr.uge.Enums.TransfertType;
import fr.uge.Payload.Payload;
import fr.uge.Reader.*;

import java.io.IOException;
import java.nio.ByteBuffer;

public class Test {
    private static void valueReadersTest(){
        var intR = new IntReader();
        var longR = new LongReader();
        var byteR = new ByteReader();

        var bb = ByteBuffer.allocate(100);
        bb.putInt(22);
        bb.putLong(10500);
        bb.put((byte) 52);

        intR.process(bb);
        System.out.println(intR.get());

        longR.process(bb);
        System.out.println(longR.get());

        byteR.process(bb);
        System.out.println(byteR.get());
        
        intR.reset();
        longR.reset();
        byteR.reset();
        
        bb.putInt(21);
        bb.putLong(10501);
        bb.put((byte) 72);
        
        intR.process(bb);
        System.out.println(intR.get());

        longR.process(bb);
        System.out.println(longR.get());

        byteR.process(bb);
        System.out.println(byteR.get());
    }

    private static void testTrameReader(){
        var buffer = ByteBuffer.allocate(1000);
        buffer.put(TransfertType.BROADCAST.getTransfert());
        buffer.put(Opcode.MESSAGE.getOpcode());
        buffer.put((byte) 4);
        buffer.put((byte) 120);
        buffer.put((byte) 4);
        buffer.put((byte) 82);
        buffer.put((byte) 231);
        buffer.putInt(65000);
        buffer.put(new Payload.MessagePayload(new Message("c'est", "le test")).encode());

        var trameReader = new TrameReader();
        trameReader.process(buffer);
        var trame = trameReader.get();
        System.out.println(trame.transfertType());
        System.out.println(trame.idSrc());
        var payload = trame.payload();
        System.out.println(payload.opcode());
        System.out.println(((Payload.MessagePayload) payload).message());

        trameReader.reset();

        buffer.put(TransfertType.BROADCAST.getTransfert());
        buffer.put(Opcode.MESSAGE.getOpcode());
        buffer.put((byte) 6);
        buffer.put((byte) 120); buffer.put((byte) 4);
        buffer.put((byte) 82); buffer.put((byte) 231);
        buffer.put((byte) 231); buffer.put((byte) 231);
        buffer.put((byte) 231); buffer.put((byte) 231);
        buffer.put((byte) 120); buffer.put((byte) 4);
        buffer.put((byte) 82); buffer.put((byte) 231);
        buffer.put((byte) 231); buffer.put((byte) 231);
        buffer.put((byte) 231); buffer.put((byte) 231);
        buffer.putInt(65010);
        buffer.put(new Payload.MessagePayload(new Message("c'est2", "le test2")).encode());

        trameReader.process(buffer);
        trame = trameReader.get();
        System.out.println(trame.transfertType());
        System.out.println(trame.idSrc());
        payload = trame.payload();
        System.out.println(payload.opcode());
        System.out.println(((Payload.MessagePayload) payload).message());
    }

    public static void main(String[] args) throws IOException {
    	//valueReadersTest();
        //testTrameReader();
//        var ad = new InetSocketAddress("A7:A7:A7:A7:A7:A7:A7:A7", 80);
//        System.out.println(ad.equals(new InetSocketAddress("A7.A7.A7.A7", 80)));
//        System.out.println(ad);
//        for(var by :ad.getAddress().getAddress()){
//            System.out.println(by);
//        }
//        System.out.println(((byte) 127));
        /*var adReader = new SocketReader();
        var buffer = ByteBuffer.allocate(1000).put(PackageFactory.packInetSocketAddress(new InetSocketAddress("www.google.fr", 80)));
        System.out.println(adReader.process(buffer));
        System.out.println(adReader.get());*/
//    	var local = new TrameLocal();
//    	local.assignPayload(new Payload.Connect(new InetSocketAddress("152.58.65.144", 80)));
//    	var buffer = ByteBuffer.allocate(1000).put(local.encode());
//    	var reader = new TrameReader();
//    	reader.process(buffer);
//    	var trame = reader.get();
//    	System.out.println(trame);
//    	System.out.println(trame.transfertType());
//    	System.out.println(((Payload.Connect)trame.payload()).inetSocketAddress());

        /*var trame = new TrameBroadcast();
        trame.assignIdSrc(new InetSocketAddress(7777));
        trame.assignPayload(new Payload.AddNode(new InetSocketAddress(7778)));
        var buffer = trame.encode().compact();
        System.out.println(buffer);

        var trameReader = new TrameReader();
        System.out.println(trameReader.process(buffer));
        var received = trameReader.get();
        System.out.println(received.transfertType());
        System.out.println(received.payload());*/

//        var add_node = new Payload.AddNode(new InetSocketAddress(7777));
//        var buffer = add_node.encode();
//        System.out.println(buffer);
//
//        var rd = new AddNodeReader();
//        System.out.println(rd.process(buffer));
//        System.out.println(rd.get());
//    	System.out.println(System.getProperty("user.dir"));
//    	var checker = Client.checkerFromDisk(Path.of("Factorizer.jar"),"fr.uge.factors.Factorizer").orElseThrow();
//    	try {
//			System.out.println(checker.check(120));
//		} catch (InterruptedException e) {
//			// TODO Auto-generated catch block
//			e.printStackTrace();
//		}
    }
}
