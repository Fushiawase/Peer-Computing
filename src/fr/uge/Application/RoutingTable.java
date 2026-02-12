package fr.uge.Application;

import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Predicate;
import java.util.stream.Collectors;

public class RoutingTable {
	private final HashMap<InetSocketAddress, InetSocketAddress> routing = new HashMap<InetSocketAddress, InetSocketAddress>();
	
	public void addRoute(InetSocketAddress dst, InetSocketAddress closest) {
		routing.put(dst, closest);
	}
	
	public InetSocketAddress getClosest(InetSocketAddress dst) {
		return routing.get(dst);
	}
	
	public List<InetSocketAddress> connectedAddresses(){
		return new ArrayList(routing.keySet());
	}

	public void removeIf(Predicate<InetSocketAddress> condition){
		routing.entrySet().removeIf(e -> condition.test(e.getKey()) || condition.test(e.getValue()));
	}
	
	@Override
	public String toString() {
		return routing.entrySet().stream().map(es -> es.getKey() + " -> " + es.getValue()).collect(Collectors.joining("\n", "Routing table :\n", "\nEnd of routing table"));
	}

}

