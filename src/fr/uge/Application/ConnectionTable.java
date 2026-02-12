package fr.uge.Application;

import fr.uge.Context.Context;

import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Predicate;
import java.util.stream.Collectors;

public class ConnectionTable {
    private final HashMap<InetSocketAddress, Context> contexts = new HashMap<InetSocketAddress, Context>();

    public void addContext(InetSocketAddress dst, Context context) {
        Objects.requireNonNull(dst);
        Objects.requireNonNull(context);

        if(contexts.keySet().contains(dst))
            return;

        contexts.put(dst, context);
    }

    public Context getContext(InetSocketAddress dst) {
        return contexts.get(dst);
    }

    public List<Context> contexts(){
        return new ArrayList(contexts.values());
    }

    public InetSocketAddress getAdress(Context context){
        return contexts.keySet()
                .stream()
                .filter(address -> this.getContext(address) == context)
                .findFirst()
                .orElse(null);
    }

    public void removeIf(Predicate<InetSocketAddress> condition){
        contexts.entrySet().removeIf(e -> condition.test(e.getKey()));
    }

    @Override
    public String toString() {
        return contexts.entrySet().stream().map(es -> es.getKey() + " -> " + es.getValue()).collect(Collectors.joining("\n", "Contexts :\n", "\nEnd of contexts"));
    }
}
