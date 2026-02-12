package fr.uge.Reader;

import java.nio.ByteBuffer;
import java.util.function.Function;

public class LongReader extends ValueReader<Long>{
    public LongReader() {
        super(ByteBuffer::getLong, Long.BYTES);
    }
}
