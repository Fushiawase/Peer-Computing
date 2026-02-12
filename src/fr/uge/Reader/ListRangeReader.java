package fr.uge.Reader;

import fr.uge.Payload.Payload;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

public class ListRangeReader implements Reader<List<Payload.Range>>{
    private enum State{
        WAIITNG_SIZE, WAIITNG_RANGES, DONE;
    }

    private State state = State.WAIITNG_SIZE;
    private final IntReader intReader = new IntReader();
    private final RangeReader rangeReader = new RangeReader();
    private int size;
    private final ArrayList<Payload.Range> ranges = new ArrayList<>();
    @Override
    public ProcessStatus process(ByteBuffer buffer) {
        switch (state){
            case WAIITNG_SIZE :
                var status = intReader.process(buffer);
                if(status != ProcessStatus.DONE){
                    return status;
                }
                size = intReader.get();
                state = State.WAIITNG_RANGES;
            case WAIITNG_RANGES:
                while (size > 0){
                    var status2 = rangeReader.process(buffer);
                    if (status2 != ProcessStatus.DONE){
                        return status2;
                    }
                    ranges.add(rangeReader.get());
                    size--;
                    rangeReader.reset();
                }
                state = State.DONE;
                return ProcessStatus.DONE;
            default:
                throw new IllegalStateException();

        }
    }

    @Override
    public List<Payload.Range> get() {
        if(state != State.DONE){
            throw new IllegalStateException();
        }
        return ranges;
    }

    @Override
    public void reset() {
        state = State.WAIITNG_SIZE;
        rangeReader.reset();
        intReader.reset();
    }
}
