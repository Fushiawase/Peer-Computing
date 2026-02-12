package fr.uge.Reader;

import fr.uge.Payload.Payload;

import java.nio.ByteBuffer;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

public class CheckerReader implements Reader<Payload.CheckerInfo>{

    private enum State{
        WAITING_URL, WAITING_CLASS, DONE;
    }

    private State state = State.WAITING_URL;
    private final StringReader stringReader = new StringReader();
    private String url;
    private String className;
    @Override
    public ProcessStatus process(ByteBuffer buffer) {
        switch (state){
            case WAITING_URL :
                var status = stringReader.process(buffer);
                if(status != ProcessStatus.DONE){
                    return status;
                }
                url = stringReader.get();
                state = State.WAITING_CLASS;
                stringReader.reset();
            case WAITING_CLASS:
                var status2 = stringReader.process(buffer);
                if(status2 != ProcessStatus.DONE){
                    return status2;
                }
                className = stringReader.get();
                state = State.DONE;
                return ProcessStatus.DONE;
            default:
                throw new IllegalStateException();
        }
    }

    @Override
    public Payload.CheckerInfo get() {
        if(state != State.DONE){
            throw new IllegalStateException();
        }
        return new Payload.CheckerInfo(url,className);
    }

    @Override
    public void reset() {
        state = State.WAITING_URL;
        stringReader.reset();
        url = null;
        className = null;
    }

    public static void main(String[] args) {
       /* String url = "https://google.fr";
        String classe = "check.java";
        var encoreurl = StandardCharsets.UTF_8.encode(url);
        var encoreclass = StandardCharsets.UTF_8.encode(classe);
        var reader = new CheckerReader();
        System.out.println(encoreurl);
        reader.process(ByteBuffer.allocate(encoreurl.remaining() + Integer.BYTES*2 + encoreclass.remaining()).putInt(encoreurl.remaining()).put(encoreurl).putInt(encoreclass.remaining()).put(encoreclass));
        System.out.println(reader.get());*/
    }
}
