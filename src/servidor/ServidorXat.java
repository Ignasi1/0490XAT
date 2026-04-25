package servidor;

import javax.swing.SwingUtilities;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class ServidorXat {

    static final int PORT = 12345;

    private static final List<ServidorGestorDelsClients> clientsConnectats = new ArrayList<>();
    private static Consumer<String> logger = System.out::println;

    private static ServerSocket serverSocket;
    private static volatile boolean servidorActiu;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new ServidorXatUI().setVisible(true));
    }

    static synchronized boolean iniciar(Consumer<String> loggerUi) {
        if (servidorActiu) {
            registrar("El servidor ja esta en execucio al port " + PORT + ".");
            return false;
        }

        logger = loggerUi == null ? System.out::println : loggerUi;
        servidorActiu = true;

        Thread filServidor = new Thread(ServidorXat::executarServidor, "servidor-xat-main");
        filServidor.setDaemon(true);
        filServidor.start();
        return true;
    }

    static synchronized void aturar() {
        if (!servidorActiu) {
            return;
        }

        servidorActiu = false;
        registrar("Aturant servidor...");

        if (serverSocket != null && !serverSocket.isClosed()) {
            try {
                serverSocket.close();
            } catch (IOException e) {
                registrar("[ERROR] No s'ha pogut tancar el socket del servidor: " + e.getMessage());
            }
        }

        List<ServidorGestorDelsClients> copiaClients = new ArrayList<>(clientsConnectats);
        for (ServidorGestorDelsClients client : copiaClients) {
            client.tancarPerServidor();
        }
        clientsConnectats.clear();

        registrar("Servidor aturat.");
    }

    static synchronized boolean estaActiu() {
        return servidorActiu;
    }

    static synchronized int totalClientsConnectats() {
        return clientsConnectats.size();
    }

    static synchronized void broadcast(String missatge, ServidorGestorDelsClients origen) {
        for (ServidorGestorDelsClients client : clientsConnectats) {
            if (client != origen) {
                client.enviarMissatge(missatge);
            }
        }
    }

    static synchronized void eliminarClient(ServidorGestorDelsClients gestor) {
        clientsConnectats.remove(gestor);
        registrar("Clients connectats: " + clientsConnectats.size());
    }

    static void registrar(String missatge) {
        logger.accept(missatge);
    }

    private static void executarServidor() {
        registrar("=== SERVIDOR DE CHAT INICIAT ===");
        registrar("Escoltant al port: " + PORT);
        registrar("Esperant clients...");
        registrar("--------------------------------");

        try (ServerSocket servidor = new ServerSocket(PORT)) {
            synchronized (ServidorXat.class) {
                serverSocket = servidor;
            }

            while (estaActiu()) {
                Socket socketClient = servidor.accept();
                registrar("[+] Nou client connectat des de: "
                        + socketClient.getInetAddress().getHostAddress());

                ServidorGestorDelsClients gestor = new ServidorGestorDelsClients(socketClient);
                synchronized (ServidorXat.class) {
                    clientsConnectats.add(gestor);
                }
                registrar("Clients connectats: " + totalClientsConnectats());

                Thread filClient = new Thread(gestor, "gestor-client-" + socketClient.getPort());
                filClient.setDaemon(true);
                filClient.start();
            }
        } catch (IOException e) {
            if (estaActiu()) {
                registrar("[ERROR] No s'ha pogut iniciar o mantenir el servidor: " + e.getMessage());
            }
        } finally {
            synchronized (ServidorXat.class) {
                servidorActiu = false;
                serverSocket = null;
            }
            registrar("Fil principal del servidor finalitzat.");
        }
    }
}