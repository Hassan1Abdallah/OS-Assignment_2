import java.util.LinkedList;
import java.util.Queue;
import java.util.Random;
import java.util.Scanner;

class semaphore {
    protected int value = 0;

    protected semaphore() {
        value = 0;
    }

    protected semaphore(int initial) {
        value = initial;
    }

    public synchronized void P() {
        value--;
        if (value < 0)
            try {
                wait();
            } catch (InterruptedException e) {
            }
    }

    public synchronized void V() {
        value++;
        if (value <= 0)
            notify();
    }
}

class Car implements Runnable {
    private int id;
    private Queue<Car> waitingQueue;
    private semaphore empty;
    private semaphore full;
    private semaphore mutex;

    public Car(int id, Queue<Car> queue, semaphore empty, semaphore full, semaphore mutex) {
        this.id = id;
        this.waitingQueue = queue;
        this.empty = empty;
        this.full = full;
        this.mutex = mutex;
    }

    public int getId() {
        return id;
    }

    @Override
    public void run() {
        System.out.println("Car " + id + " arrived."); 

        empty.P(); 

        mutex.P();

        waitingQueue.add(this);
        System.out.println("Car " + id + " enters the queue."); 

        mutex.V();

        full.V(); 
    }
}

class Pump implements Runnable {
    private int id;
    private Queue<Car> waitingQueue;
    private semaphore empty;
    private semaphore full;
    private semaphore mutex;
    private semaphore pumpsSemaphore; 
    private Random rand = new Random();
    
    private semaphore servicesDone; 

    public Pump(int id, Queue<Car> queue, semaphore empty, semaphore full, semaphore mutex, semaphore pumps, semaphore servicesDone) {
        this.id = id;
        this.waitingQueue = queue;
        this.empty = empty;
        this.full = full;
        this.mutex = mutex;
        this.pumpsSemaphore = pumps;
        this.servicesDone = servicesDone;
    }

    @Override
    public void run() {
        while (true) { 
            try {
                System.out.println("Pump " + id + " is free, waiting for a car...");
                full.P(); 

                mutex.P();

                Car car = waitingQueue.remove();
                System.out.println("Pump " + id + ": Car " + car.getId() + " Occupied."); 

                mutex.V();

                empty.V(); 

                pumpsSemaphore.P(); 
                System.out.println("Pump " + id + ": Car " + car.getId() + " begins service at Bay " + id); 

                Thread.sleep(1000 + rand.nextInt(2000));

                System.out.println("Pump " + id + ": Car " + car.getId() + " finishes service."); 
                System.out.println("Pump " + id + ": Bay " + id + " is now free.");
                pumpsSemaphore.V(); 

                servicesDone.V();

            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }
    }
}

public class ServiceStation {

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        System.out.print("Enter Waiting area capacity (K): ");
        int K = scanner.nextInt(); 

        System.out.print("Enter Number of service bays (Pumps) (N): ");
        int N = scanner.nextInt(); 

        System.out.print("Enter Number of cars arriving (C): ");
        int C = scanner.nextInt(); 

        Queue<Car> waitingQueue = new LinkedList<>();
        
        semaphore empty = new semaphore(K); 
        semaphore full = new semaphore(0);  
        semaphore mutex = new semaphore(1); 
        semaphore pumpsSemaphore = new semaphore(N);
        
        semaphore servicesDone = new semaphore(0); 

        System.out.println("\nSimulation Started");
        System.out.println("Waiting Area: " + K + ", Pumps: " + N + ", Cars: " + C + "\n");

        for (int i = 1; i <= N; i++) {
            Pump pump = new Pump(i, waitingQueue, empty, full, mutex, pumpsSemaphore, servicesDone);
            Thread pumpThread = new Thread(pump);
            pumpThread.start();
        }

        Thread[] carThreads = new Thread[C];
        for (int i = 1; i <= C; i++) {
            Car car = new Car(i, waitingQueue, empty, full, mutex);
            carThreads[i - 1] = new Thread(car);
            carThreads[i - 1].start();

            try {
                Thread.sleep(500 + new Random().nextInt(500));
            } catch (InterruptedException e) {
            }
        }

        for (int i = 0; i < C; i++) {
            try {
                carThreads[i].join(); 
            } catch (InterruptedException e) {
            }
        }
        
        for (int i = 0; i < C; i++) {
            servicesDone.P(); 
        }

        System.out.println("\nAll " + C + " services are complete, Simulation ends.");
        
        System.exit(0);
    }
}