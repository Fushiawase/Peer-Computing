package fr.uge.Reader;

import java.nio.ByteBuffer;
import java.util.function.Function;

public class ByteReader extends ValueReader<Byte>{
    public ByteReader() {
        super(ByteBuffer::get, 1);
    }
}
