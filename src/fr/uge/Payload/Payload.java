package fr.uge.Payload;

import java.net.InetSocketAddress;
import java.net.URL;
import java.nio.ByteBuffer;
import java.nio.charset.Charset;
import java.util.List;

import fr.uge.Enums.Opcode;
import fr.uge.Reader.Message;



public sealed interface Payload permits Payload.MessagePayload, Payload.Work_Response_Result,Payload.Response,Payload.Connect_KO,
Payload.AddNode,Payload.deconnexion_Denie,Payload.deconnexion_Granted,Payload.Connect,Payload.Connect_OK,Payload.Deconnexion_REQUEST,Payload.RECONNECT,
Payload.work_Request,Payload.work_Assignement,Payload.work_Response, Payload.disconnecter, Payload.please_RECONNECT, Payload.Thread_Available{

	static final int ID_VALUE = 5+ Integer.BYTES;
	static final Charset UTF8 = Charset.forName("UTF-8");

	public Opcode opcode();

	public ByteBuffer encode();

	public record Range(long inf, long sup){
		static final int SIZE =  Long.BYTES  * 2;

	}

	public record CheckerInfo(String url, String className){

	}

	public static ByteBuffer encodeInetSocketAddress(InetSocketAddress address){
        var addressBytes = address.getAddress().getAddress();
        var bytesSize = addressBytes.length;
        var buffer = ByteBuffer.allocate(1 + bytesSize + Integer.BYTES);
        switch (bytesSize){
            case 4:
                buffer.put((byte) 4);
                break;
            case 16:
                buffer.put((byte) 6);
                break;
            default:
                throw new IllegalArgumentException("Unsupported IP type");
        }
        buffer.put(addressBytes);
        buffer.putInt(address.getPort());
        return buffer.flip();
    }

	private static ByteBuffer encodeListAdress(List<InetSocketAddress> addressList){
		var size = addressList.size();
		var encodedAddressesList = addressList.stream().map(isa -> encodeInetSocketAddress(isa)).toList();
		var buffer = ByteBuffer.allocate(encodedAddressesList.stream().mapToInt(ByteBuffer::remaining).sum() + Integer.SIZE);
		buffer.putInt(size);
		encodedAddressesList.stream().forEach(buffer::put);
		return buffer.flip();
	}

	public record MessagePayload(Message message) implements Payload{
		@Override
		public Message message(){
			return message;
		}
		@Override
		public Opcode opcode() {
			return Opcode.MESSAGE;
		}

		@Override
		public ByteBuffer encode() {
			var loginBuffer = UTF8.encode(message.login());
			var messageBuffer = UTF8.encode(message.text());
			var loginSize = loginBuffer.remaining();
			var messageSize = messageBuffer.remaining();
			var buffer = ByteBuffer.allocate(Byte.BYTES+Integer.BYTES * 2 + loginSize + messageSize);
			buffer.put((byte) 3).putInt(loginSize).put(loginBuffer).putInt(messageSize).put(messageBuffer);
			return buffer.flip();
		}
	}


	public record  Connect(InetSocketAddress inetSocketAddress) implements  Payload{
		public Opcode opcode() {
			return Opcode.CONNECT;
		}

		@Override
		public ByteBuffer encode() {
			var encoceadress= encodeInetSocketAddress(inetSocketAddress);
			return ByteBuffer.allocate(Byte.BYTES+encoceadress.remaining()).put((byte)0).put(encoceadress).flip();

		}
	}

	public record  Connect_OK(InetSocketAddress inetSocketAddress, List<InetSocketAddress> addressList) implements  Payload{
		public Opcode opcode() {
			return Opcode.CONNECT_OK;
		}
		
		@Override
		public ByteBuffer encode() {
			var addressBuffer = encodeInetSocketAddress(inetSocketAddress);
			var listBuffer = encodeListAdress(addressList);
			return ByteBuffer.allocate(Byte.BYTES + addressBuffer.remaining() + listBuffer.remaining()).put((byte)1).put(addressBuffer).put(listBuffer).flip();
		}
	}

	public record  Connect_KO() implements  Payload{
		public Opcode opcode() {
			return Opcode.CONNECT_KO;
		}

		@Override
		public ByteBuffer encode() {
			return ByteBuffer.allocate(Byte.BYTES).put((byte) 2).flip();
		}
	}

	public record AddNode(InetSocketAddress daughter) implements Payload{


		@Override
		public Opcode opcode() {
			return Opcode.ADD_NODE;
		}
		
		@Override
		public ByteBuffer encode() {
			var encoceadress= encodeInetSocketAddress(daughter);
			return ByteBuffer.allocate(Byte.BYTES+encoceadress.remaining()).put((byte)4).put(encoceadress).flip();

		}
	}

	public record Deconnexion_REQUEST(List<InetSocketAddress> addressList) implements Payload{


		@Override
		public Opcode opcode() {
			return Opcode.DECONNEXION_REQUEST;
		}

		@Override
		public ByteBuffer encode() {
			var encoceadress= encodeListAdress(addressList);
			return ByteBuffer.allocate(Byte.BYTES+encoceadress.remaining()).put((byte)10).put(encoceadress).flip();
		}
	}

	public record disconnecter(InetSocketAddress id_src, InetSocketAddress id) implements Payload{


		@Override
		public Opcode opcode() {
			return Opcode.DISCONNECTED;
		}

		@Override
		public ByteBuffer encode() {
			var source = encodeInetSocketAddress(id_src);
			var idapp = encodeInetSocketAddress(id);
			return ByteBuffer.allocate(Byte.BYTES+source.remaining() + idapp.remaining()).put((byte) 14).put(source).put(idapp).flip();
		}
	}

	public record please_RECONNECT(InetSocketAddress mother) implements Payload{


		@Override
		public Opcode opcode() {
			return Opcode.PLEASE_RECONNECT;
		}

		@Override
		public ByteBuffer encode() {
			var encoceadress= encodeInetSocketAddress(mother);
			return ByteBuffer.allocate(Byte.BYTES+encoceadress.remaining()).put((byte)13).put(encoceadress).flip();

		}
	}
	public record deconnexion_Denie() implements Payload{


		@Override
		public Opcode opcode() {
			return Opcode.DECONNEXION_DENIED;
		}

		@Override
		public ByteBuffer encode() {
			return ByteBuffer.allocate(Byte.BYTES).put((byte)11);
		}
	}

	public record deconnexion_Granted() implements Payload{

		@Override
		public Opcode opcode() {
			return Opcode.DECONNEXION_GRANTED;
		}

		@Override
		public ByteBuffer encode() {
			return ByteBuffer.allocate(Byte.BYTES).put((byte)12).flip();
		}
	}

	public record RECONNECT(InetSocketAddress id, List<InetSocketAddress> listDescendant) implements Payload{

		@Override
		public Opcode opcode() {
			return Opcode.RECONNECT;
		}

		@Override
		public ByteBuffer encode() {
			var idBuffer = encodeInetSocketAddress(id);
			var listBuffer = encodeListAdress(listDescendant);
			return ByteBuffer.allocate(Byte.BYTES + idBuffer.remaining() + listBuffer.remaining()).put((byte)15).put(idBuffer).put(listBuffer).flip();
		}
	}

	public record work_Request( long request_id, CheckerInfo checker,Range total_range, long nb_uc_max ) implements Payload{

		@Override
		public Opcode opcode() {
			return Opcode.WORK_REQUEST;
		}

		@Override
		public ByteBuffer encode() {
			var url =  UTF8.encode(checker.url.toString());
			var className = UTF8.encode(checker.className);
			ByteBuffer buffer = ByteBuffer.allocate( Byte.BYTES + url.remaining() + className.remaining() + Long.BYTES * 4 + Integer.BYTES*2 );
			return buffer.put((byte)5 ).putLong(request_id).putInt(url.remaining()).put(url).putInt(className.remaining()).put(className).putLong(total_range.inf).putLong(total_range.sup).putLong(nb_uc_max).flip();
		}
	}

	public record work_Response(long request_id, long nb_uc) implements Payload{

		@Override
		public Opcode opcode() {
			return Opcode.WORK_RESPONSE;
		}

		@Override
		public ByteBuffer encode() {

			var buffer = ByteBuffer.allocate(Byte.BYTES + Long.BYTES*2);
			return buffer.put((byte) 6).putLong(request_id).putLong(nb_uc).flip();
		}
	}

	public record  work_Assignement(long request_id,List<Range> ranges) implements Payload{

		@Override
		public Opcode opcode() {
			return Opcode.WORK_ASSIGNEMENT;
		}

		private ByteBuffer encodeRanges(){
			var buffer = ByteBuffer.allocate(Range.SIZE * ranges.size() + Integer.BYTES).putInt(ranges.size());
			for (var range : ranges){
				buffer.putLong(range.inf).putLong(range.sup);
			}
			return buffer.flip();
		}

		@Override
		public ByteBuffer encode() {
			var encodeRanges = encodeRanges();
			var buffer = ByteBuffer.allocate(Byte.BYTES + encodeRanges.remaining() + Long.BYTES);
			return buffer.put((byte) 7).putLong(request_id).put(encodeRanges).flip();
		}
	}
	
	public record Response(long value, byte code, String result) implements Payload{
		public Response(long value, byte code) {
			this(value, code, "");
		}
		
		@Override
		public Opcode opcode() {
			return Opcode.RESPONSE;
		}

		@Override
		public ByteBuffer encode() {
			var resultBuffer = UTF8.encode(result);
			var remaining = resultBuffer.remaining();
			ByteBuffer stringBuffer = null;
			if(remaining > 0) {
				stringBuffer = ByteBuffer.allocate(Integer.BYTES + remaining);
				stringBuffer.putInt(remaining).put(resultBuffer).flip();
			}
			else {
				stringBuffer = ByteBuffer.allocate(0);
			}
			return ByteBuffer.allocate(Long.BYTES + 1 + stringBuffer.remaining()).putLong(value).put(code).put(stringBuffer).flip();
		}
	}
	
	public record Work_Response_Result(long requestId, Response response) implements Payload{
		@Override
		public Opcode opcode() {
			return Opcode.WORK_RESPONSE_RESULT;
		}

		@Override
		public ByteBuffer encode() {
			var responseBuffer = response.encode();
			return ByteBuffer.allocate(Byte.BYTES+Long.BYTES + responseBuffer.remaining()).put((byte) 9).putLong(requestId).put(responseBuffer).flip();
		}
		
	}

	public record Thread_Available(InetSocketAddress fromApplication) implements Payload{
		@Override
		public Opcode opcode() { return Opcode.THREAD_AVAILABLE; }

		@Override
		public ByteBuffer encode() {
			return encodeInetSocketAddress(fromApplication);
		}
	}

	public static void main(String[] args) {
		/*var connect = new Connect(new InetSocketAddress("142.250.179.67", 7777));
		var reader = new SocketReader();
		var connectBuffer = connect.encode();
		reader.process(ByteBuffer.allocate(connectBuffer.remaining()).put(connectBuffer));
		System.out.println(reader.get());*/

		/*var connect = new Connect_OK(new InetSocketAddress("142.250.179.67", 7777), List.of(new InetSocketAddress("122.210.179.67", 7774),new InetSocketAddress("142.250.173.67", 7778),new InetSocketAddress("141.210.179.67", 7779)));
		var idReader = new SocketReader();
		var idlistreader = new ListIdReader();
		var connectBuffer = connect.encode();
		connectBuffer = ByteBuffer.allocate(connectBuffer.remaining()).put(connectBuffer);
		idReader.process(connectBuffer);
		idlistreader.process(connectBuffer);
		System.out.println(idReader.get());
		System.out.println(idlistreader.get());*/



	}
}
