package fr.uge.Reader;

import java.nio.ByteBuffer;

public class IntReader extends ValueReader<Integer>{
    public IntReader() {
        super(ByteBuffer::getInt, Integer.BYTES);
    }
}
