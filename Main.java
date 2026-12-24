import java.util.*;
enum Priority { PRIORITY,NORMAL}
class Bag {
    final String id, destination;
    final Priority priority;
    Bag(String id, String destination, Priority priority) {
        if (id == null || id.isBlank() || destination == null || destination.isBlank())
            throw new IllegalArgumentException("Bag ID and destination are required");
        this.id = id;
        this.destination = destination;
        this.priority = Objects.requireNonNull(priority);
    }
}
class BeltSegment {
    private boolean ready = true;
    boolean isReady() {
        return ready;
    }void setReady(boolean ready) {
        this.ready = ready;
    }
}
class DestinationLane {
    final String name;
    private final int capacity;
    private final Queue<Bag> bags = new ArrayDeque<>();
    DestinationLane(String name, int capacity) {
        if (capacity <= 0)
            throw new IllegalArgumentException("Capacity must be positive");
        this.name = name;
        this.capacity = capacity;
    }boolean hasSpace() {
        return bags.size() < capacity;
    }
    boolean accept(Bag bag) {
        if (!hasSpace())
            return false;
        bags.offer(bag);
        System.out.println("Lane " + name + " accepted bag: " + bag.id);
        return true;
    }
}
class Diverter {
    void divert(Bag bag, DestinationLane lane) {
        if (!lane.accept(bag))
            throw new IllegalStateException("Lane became full");
    }
}class BaggageRouter {
    private final Map<String, DestinationLane> lanes = new HashMap<>();
    private final Diverter diverter = new Diverter();
    private final BeltSegment segment;
    private final PriorityQueue<Bag> buffer = new PriorityQueue<>(
        Comparator.comparing((Bag b) -> b.priority).thenComparing(b -> b.id)
    );
    private final Set<String> seen = new HashSet<>();
    private final int bufferCapacity;
    BaggageRouter(BeltSegment segment, int bufferCapacity) {
        if (bufferCapacity <= 0)
            throw new IllegalArgumentException();
        this.segment = segment;
        this.bufferCapacity = bufferCapacity;
    }
    void addLane(DestinationLane lane) {
        lanes.put(lane.name, lane);
    }
    void route(Bag bag) {
        if (!seen.add(bag.id)) {
            System.out.println("Rejected ID: " + bag.id);
            return;
        }
        DestinationLane lane = lanes.get(bag.destination);
        if (lane == null) {
            System.out.println("Rejected Bag unknown destination: " + bag.destination);
            return;
        }
        if (!segment.isReady()) {
            bufferOrReject(bag, "belt not ready");
            return;
        }
        if (lane.hasSpace()) {
            diverter.divert(bag, lane);
        } else {
            bufferOrReject(bag, "destination lane full");
        }
    }
    private void bufferOrReject(Bag bag, String reason) {
        if (buffer.size() >= bufferCapacity) {
            System.out.println("Rejected Bag " + bag.id + " (" + reason + ", buffer full)");
            return;
        }
        buffer.offer(bag);
        System.out.println("Buffered Bag " + bag.id + " (" + reason + ")");
    }
    int bufferedCount() {
        return buffer.size();
    }
    void retryBuffered() {
        List<Bag> remaining = new ArrayList<>();
        while (!buffer.isEmpty()) {
            Bag bag = buffer.poll();
            DestinationLane lane = lanes.get(bag.destination);
            if (segment.isReady() && lane != null && lane.hasSpace()) {
                diverter.divert(bag, lane);
            } else {
                remaining.add(bag);
            }
        }
        buffer.addAll(remaining);
    }
}
class Sensor {
    private final BaggageRouter router;

    Sensor(BaggageRouter router) {
        this.router = router;
    }void detect(Bag bag) {
        System.out.println("Sensor detected " + bag.id);
        router.route(bag);
    }
}
public class Main {
    public static void main(String[] args) {
        BeltSegment segment = new BeltSegment();
        BaggageRouter router = new BaggageRouter(segment, 2);
        router.addLane(new DestinationLane("A", 1));
        router.addLane(new DestinationLane("B", 2));
        Sensor sensor = new Sensor(router);
        sensor.detect(new Bag("B101", "A", Priority.NORMAL));
        sensor.detect(new Bag("B102", "A", Priority.PRIORITY));
        sensor.detect(new Bag("B103", "B", Priority.NORMAL));
        sensor.detect(new Bag("B102", "A", Priority.NORMAL));
        System.out.println("Buffered before retry: " + router.bufferedCount());
        router.retryBuffered();
        System.out.println("Buffered after retry: " + router.bufferedCount());
    }
}
