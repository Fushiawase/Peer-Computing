package fr.uge.Reader;

import fr.uge.Payload.Payload;

import java.nio.ByteBuffer;

public class RangeReader implements Reader<Payload.Range>{
    private enum State{
        WAITING_INF, WAITING_SUP, DONE;
    }
    private long inf;
    private long sup;
    private final LongReader longReader = new LongReader();
    private State state = State.WAITING_INF;
    @Override
    public ProcessStatus process(ByteBuffer buffer) {
        switch (state){
            case WAITING_INF :
                var status = longReader.process(buffer);
                if(status != ProcessStatus.DONE){
                    return status;
                }
                inf = longReader.get();
                state = State.WAITING_SUP;
                longReader.reset();
            case WAITING_SUP:
                var status2 = longReader.process(buffer);
                if(status2 != ProcessStatus.DONE){
                    return status2;
                }
                sup = longReader.get();
                state = State.DONE;
                return ProcessStatus.DONE;
            default:
                throw new IllegalStateException();
        }
    }

    @Override
    public Payload.Range get() {
        if(state != State.DONE){
            throw new IllegalStateException();
        }
        return new Payload.Range(inf,sup);
    }

    @Override
    public void reset() {
        state = State.WAITING_INF;
        longReader.reset();
        inf = 0;
        sup = 0;
    }
}
