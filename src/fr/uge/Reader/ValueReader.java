package fr.uge.Reader;

import java.nio.ByteBuffer;
import java.util.Objects;
import java.util.function.Function;

public class ValueReader<T> implements Reader<T> {
    private enum State {
        DONE, WAITING, ERROR
    };

    private final Function<ByteBuffer, T> getValue;
    private int valueSize;

    public ValueReader(Function<ByteBuffer, T> getValue, int valueSize){
        Objects.requireNonNull(getValue);
        if(valueSize < 1) throw new IllegalArgumentException("Size must be positive");

        this.getValue = getValue;
        this.valueSize = valueSize;
        internalBuffer = ByteBuffer.allocate(valueSize);
    }

    private ValueReader.State state = ValueReader.State.WAITING;
    private final ByteBuffer internalBuffer; // write-mode
    private T value;

    @Override
    public Reader.ProcessStatus process(ByteBuffer buffer) {
        if (state == ValueReader.State.DONE || state == ValueReader.State.ERROR) {
            throw new IllegalStateException();
        }
        buffer.flip();
        try {
            if (buffer.remaining() <= internalBuffer.remaining()) {
                internalBuffer.put(buffer);
            } else {
                var oldLimit = buffer.limit();
                buffer.limit(internalBuffer.remaining());
                internalBuffer.put(buffer);
                buffer.limit(oldLimit);
            }
        } finally {
            buffer.compact();
        }
        if (internalBuffer.hasRemaining()) {
            return Reader.ProcessStatus.REFILL;
        }
        state = ValueReader.State.DONE;
        internalBuffer.flip();
        value = getValue.apply(internalBuffer);
        return Reader.ProcessStatus.DONE;
    }

    @Override
    public T get() {
        if (state != ValueReader.State.DONE) {
            throw new IllegalStateException();
        }
        return value;
    }

    @Override
    public void reset() {
        state = ValueReader.State.WAITING;
        internalBuffer.clear();
    }
}
