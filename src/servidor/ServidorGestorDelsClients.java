package servidor;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

public class ServidorGestorDelsClients implements Runnable {

    private final Socket socket;
    private BufferedReader entrada;
    private PrintWriter sortida;
    private String nomUsuari;

    private boolean desconnectat;

    public ServidorGestorDelsClients(Socket socket) {
        this.socket = socket;
        try {
            entrada = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            sortida = new PrintWriter(socket.getOutputStream(), true);
        } catch (IOException e) {
            ServidorXat.registrar("[ERROR] No s'han pogut crear els fluxos: " + e.getMessage());
        }
    }

    @Override
    public void run() {
        try {
            sortida.println("Benvingut/da al chat! Escriu el teu nom:");
            nomUsuari = entrada.readLine();

            if (nomUsuari == null || nomUsuari.isBlank()) {
                nomUsuari = "Anonim-" + socket.getPort();
            }

            ServidorXat.registrar("[+] L'usuari '" + nomUsuari + "' s'ha unit al chat.");
            ServidorXat.broadcast("*** " + nomUsuari + " s'ha unit al chat ***", this);
            sortida.println("Connectat/da! Ja pots escriure missatges.");

            String missatgeRebut;
            while ((missatgeRebut = entrada.readLine()) != null) {
                if (missatgeRebut.equalsIgnoreCase("sortir")) {
                    break;
                }

                String missatgeFormatat = "[" + nomUsuari + "]: " + missatgeRebut;
                ServidorXat.registrar(missatgeFormatat);
                enviarMissatge(missatgeFormatat);
                ServidorXat.broadcast(missatgeFormatat, this);
            }
        } catch (IOException e) {
            ServidorXat.registrar("[-] Connexio perduda amb: " + nomUsuari);
        } finally {
            desconnectar();
        }
    }

    public void enviarMissatge(String missatge) {
        if (sortida != null) {
            sortida.println(missatge);
        }
    }

    public void tancarPerServidor() {
        enviarMissatge("*** Servidor aturat. Connexio finalitzada. ***");
        desconnectar();
    }

    private synchronized void desconnectar() {
        if (desconnectat) {
            return;
        }
        desconnectat = true;

        try {
            ServidorXat.eliminarClient(this);
            if (nomUsuari != null) {
                ServidorXat.broadcast("*** " + nomUsuari + " ha sortit del chat ***", this);
                ServidorXat.registrar("[-] L'usuari '" + nomUsuari + " s'ha desconnectat.");
            }
            socket.close();
        } catch (IOException e) {
            ServidorXat.registrar("[ERROR] Tancant socket: " + e.getMessage());
        }
    }
}
