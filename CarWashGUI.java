import java.awt.*;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;
import java.util.Random;
import javax.swing.*;

public class CarWashGUI extends JFrame {

    private JTextField kField, nPumpsField, cCarsField;
    private JButton startButton;
    private JTextArea logArea;
    private JPanel pumpsPanel;
    private JPanel queuePanel;
    private JLabel[] pumpLabels;
    private JLabel[] queueLabels;

    private List<Thread> pumpThreads;
    private List<Pump> pumpObjects;
    private Thread simulationThread;

    public CarWashGUI() {
        setTitle("Car Wash Simulation (Assignment 2)");
        setSize(800, 600);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));

        JPanel inputPanel = new JPanel(new FlowLayout());
        inputPanel.setBorder(BorderFactory.createTitledBorder("Inputs"));
        kField = new JTextField("5", 3);
        nPumpsField = new JTextField("3", 3);
        cCarsField = new JTextField("8", 3);
        startButton = new JButton("Start Simulation");

        inputPanel.add(new JLabel("Waiting Area (K):"));
        inputPanel.add(kField);
        inputPanel.add(new JLabel("Pumps (N):"));
        inputPanel.add(nPumpsField);
        inputPanel.add(new JLabel("Cars (C):"));
        inputPanel.add(cCarsField);
        inputPanel.add(startButton);
        add(inputPanel, BorderLayout.NORTH);

        JPanel visualPanel = new JPanel(new GridLayout(2, 1, 10, 10));
        visualPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        pumpsPanel = new JPanel();
        pumpsPanel.setBorder(BorderFactory.createTitledBorder("Service Bays (Pumps)"));
        visualPanel.add(pumpsPanel);

        queuePanel = new JPanel();
        queuePanel.setBorder(BorderFactory.createTitledBorder("Waiting Queue"));
        visualPanel.add(queuePanel);

        add(visualPanel, BorderLayout.CENTER);

        logArea = new JTextArea(15, 70);
        logArea.setEditable(false);
        JScrollPane scrollPane = new JScrollPane(logArea);
        scrollPane.setBorder(BorderFactory.createTitledBorder("Simulation Log"));
        add(scrollPane, BorderLayout.SOUTH);

        startButton.addActionListener(e -> startNewSimulation());

        PrintStream printStream = new PrintStream(new CustomOutputStream(logArea));
        System.setOut(printStream);
        System.setErr(printStream);
    }

    private void startNewSimulation() {
        stopPreviousSimulation();

        logArea.setText("");

        try {
            int K = Integer.parseInt(kField.getText());
            int N = Integer.parseInt(nPumpsField.getText());
            int C = Integer.parseInt(cCarsField.getText());

            setupVisuals(N, K);
            
            simulationThread = new Thread(() -> {
                runSimulationLogic(K, N, C);
            });
            simulationThread.start();
            
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Please enter valid numbers.", "Input Error", JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private void setupVisuals(int N, int K) {
        pumpLabels = new JLabel[N];
        queueLabels = new JLabel[K];
        
        pumpsPanel.removeAll();
        queuePanel.removeAll();
        
        pumpsPanel.setLayout(new GridLayout(1, N, 5, 5));
        queuePanel.setLayout(new GridLayout(1, K, 5, 5));

        for (int i = 0; i < N; i++) {
            pumpLabels[i] = new JLabel("Pump " + (i + 1), SwingConstants.CENTER);
            pumpLabels[i].setOpaque(true);
            pumpLabels[i].setBackground(Color.GREEN.brighter());
            pumpLabels[i].setBorder(BorderFactory.createLineBorder(Color.black));
            pumpsPanel.add(pumpLabels[i]);
        }
        
        for (int i = 0; i < K; i++) {
            queueLabels[i] = new JLabel("Empty", SwingConstants.CENTER);
            queueLabels[i].setOpaque(true);
            queueLabels[i].setBackground(Color.LIGHT_GRAY);
            queueLabels[i].setBorder(BorderFactory.createLineBorder(Color.darkGray));
            queuePanel.add(queueLabels[i]);
        }
        
        revalidate();
        repaint();
    }

    private void stopPreviousSimulation() {
        if (pumpObjects != null) {
            for (Pump pump : pumpObjects) {
                pump.stopRunning();
            }
        }
        if (pumpThreads != null) {
            for (Thread t : pumpThreads) {
                t.interrupt();
            }
        }
        if (simulationThread != null) {
            simulationThread.interrupt();
        }
    }

    private void runSimulationLogic(int K, int N, int C) {
        try {
            Queue<Car> waitingQueue = new LinkedList<>();
            semaphore empty = new semaphore(K);
            semaphore full = new semaphore(0);
            semaphore mutex = new semaphore(1);
            semaphore pumpsSemaphore = new semaphore(N);
            semaphore servicesDone = new semaphore(0);

            System.out.println("\nSimulation Started");
            System.out.println("Waiting Area: " + K + ", Pumps: " + N + ", Cars: " + C + "\n");

            pumpThreads = new ArrayList<>();
            pumpObjects = new ArrayList<>();

            for (int i = 0; i < N; i++) {
                Pump pump = new Pump(i + 1, waitingQueue, empty, full, mutex, pumpsSemaphore, servicesDone, pumpLabels[i], queueLabels);
                Thread pumpThread = new Thread(pump);
                pumpObjects.add(pump);
                pumpThreads.add(pumpThread);
                pumpThread.start();
            }

            Thread[] carThreads = new Thread[C];
            for (int i = 1; i <= C; i++) {
                Car car = new Car(i, waitingQueue, empty, full, mutex, queueLabels);
                carThreads[i - 1] = new Thread(car);
                carThreads[i - 1].start();
                Thread.sleep(500 + new Random().nextInt(500));
            }

            for (int i = 0; i < C; i++) {
                carThreads[i].join();
            }

            for (int i = 0; i < C; i++) {
                servicesDone.P();
            }

            System.out.println("\nAll " + C + " services are complete.");
            
            System.out.println("Stopping all pumps...");
            for (Pump pump : pumpObjects) {
                pump.stopRunning();
            }
            for (Thread pumpThread : pumpThreads) {
                pumpThread.interrupt();
            }

        } catch (InterruptedException e) {
            System.out.println("Simulation was interrupted by user.");
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            CarWashGUI gui = new CarWashGUI();
            gui.setLocationRelativeTo(null);
            gui.setVisible(true);
        });
    }
}

class semaphore {
    protected int value = 0;

    protected semaphore() { value = 0; }
    protected semaphore(int initial) { value = initial; }

    public synchronized void P() throws InterruptedException {
        value--;
        if (value < 0) {
            wait();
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
    private JLabel[] queueLabels;

    public Car(int id, Queue<Car> queue, semaphore empty, semaphore full, semaphore mutex, JLabel[] queueLabels) {
        this.id = id;
        this.waitingQueue = queue;
        this.empty = empty;
        this.full = full;
        this.mutex = mutex;
        this.queueLabels = queueLabels;
    }

    public int getId() { return id; }

    @Override
    public void run() {
        try {
            System.out.println("Car " + id + " arrived.");
            empty.P();
            mutex.P();
            
            waitingQueue.add(this);
            System.out.println("Car " + id + " enters the queue.");
            
            SwingUtilities.invokeLater(() -> {
                for (JLabel label : queueLabels) {
                    if (label.getText().equals("Empty")) {
                        label.setText("Car " + id);
                        label.setBackground(Color.YELLOW);
                        break;
                    }
                }
            });
            // ---------------------------

            mutex.V();
            full.V();
        } catch (InterruptedException e) {
            System.out.println("Car " + id + " was interrupted and left.");
        }
    }
}

class Pump implements Runnable {
    private int id;
    private int pumpIndex;
    private Queue<Car> waitingQueue;
    private semaphore empty, full, mutex, pumpsSemaphore, servicesDone;
    private Random rand = new Random();
    private volatile boolean running = true;

    private JLabel pumpLabel;
    private JLabel[] queueLabels;

    public Pump(int id, Queue<Car> queue, semaphore empty, semaphore full, semaphore mutex, semaphore pumps,
            semaphore servicesDone, JLabel pumpLabel, JLabel[] queueLabels) {
        this.id = id;
        this.pumpIndex = id - 1; 
        this.waitingQueue = queue;
        this.empty = empty;
        this.full = full;
        this.mutex = mutex;
        this.pumpsSemaphore = pumps;
        this.servicesDone = servicesDone;
        this.pumpLabel = pumpLabel;
        this.queueLabels = queueLabels;
    }

    public void stopRunning() {
        this.running = false;
    }

    @Override
    public void run() {
        while (running) {
            try {
                System.out.println("Pump " + id + " is free, waiting for a car...");
                full.P();
                
                if (!running) break; 

                mutex.P();
                Car car = waitingQueue.remove();
                System.out.println("Pump " + id + ": Car " + car.getId() + " Occupied.");
                
                SwingUtilities.invokeLater(() -> {
                    for (JLabel label : queueLabels) {
                        if (label.getText().equals("Car " + car.getId())) {
                            label.setText("Empty");
                            label.setBackground(Color.LIGHT_GRAY);
                            break;
                        }
                    }
                });
                
                mutex.V();
                empty.V();

                pumpsSemaphore.P();
                System.out.println("Pump " + id + ": Car " + car.getId() + " begins service at Bay " + id);

                SwingUtilities.invokeLater(() -> {
                    pumpLabel.setText("Car " + car.getId());
                    pumpLabel.setBackground(Color.RED.darker());
                });

                Thread.sleep(1000 + rand.nextInt(2000));

                System.out.println("Pump " + id + ": Car " + car.getId() + " finishes service.");
                System.out.println("Pump " + id + ": Bay " + id + " is now free.");
                
                SwingUtilities.invokeLater(() -> {
                    pumpLabel.setText("Pump " + id);
                    pumpLabel.setBackground(Color.GREEN.brighter());
                });

                pumpsSemaphore.V();
                servicesDone.V();

            } catch (InterruptedException e) {
                this.running = false;
            }
        }
        System.out.println("Pump " + id + " is shutting down.");
    }
}

class CustomOutputStream extends OutputStream {
    private JTextArea textArea;

    public CustomOutputStream(JTextArea textArea) {
        this.textArea = textArea;
    }

    @Override
    public void write(int b) throws IOException {
        SwingUtilities.invokeLater(() -> {
            textArea.append(String.valueOf((char) b));
            textArea.setCaretPosition(textArea.getDocument().getLength());
        });
    }
}