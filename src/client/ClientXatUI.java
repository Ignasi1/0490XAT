package client;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.net.UnknownHostException;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public class ClientXatUI extends JFrame {

    private static final DateTimeFormatter FORMAT_HORA = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final String nomUsuari;
    private final String adreca;
    private final int port;

    private final JTextArea areaMissatges;
    private final JTextField campMissatge;
    private final JButton botoEnviar;

    private Socket socket;
    private BufferedReader entradaServidor;
    private PrintWriter sortidaServidor;

    private volatile boolean tancant;

    public ClientXatUI(String nomUsuari, String adreca, int port) {
        this.nomUsuari = nomUsuari;
        this.adreca = adreca;
        this.port = port;

        setTitle("Client Xat - " + nomUsuari);
        setSize(700, 420);
        setLocationByPlatform(true);
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);

        areaMissatges = new JTextArea();
        areaMissatges.setEditable(false);
        areaMissatges.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));

        campMissatge = new JTextField();
        botoEnviar = new JButton("Enviar");

        construirInterficie();
        registrarEvents();
        connectar();
    }

    private void construirInterficie() {
        JScrollPane scroll = new JScrollPane(areaMissatges);
        scroll.setBorder(BorderFactory.createTitledBorder("Conversa"));

        JPanel peu = new JPanel(new BorderLayout(8, 8));
        peu.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        peu.add(campMissatge, BorderLayout.CENTER);
        peu.add(botoEnviar, BorderLayout.EAST);

        setLayout(new BorderLayout());
        add(scroll, BorderLayout.CENTER);
        add(peu, BorderLayout.SOUTH);
    }

    private void registrarEvents() {
        botoEnviar.addActionListener(e -> enviarMissatge());
        campMissatge.addActionListener(e -> enviarMissatge());

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                tancarConnexio(true);
            }
        });
    }

    private void connectar() {
        appendLocal("Connectant a " + adreca + ":" + port + " ...");

        Thread filConnexio = new Thread(() -> {
            try {
                socket = new Socket(adreca, port);
                entradaServidor = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                sortidaServidor = new PrintWriter(socket.getOutputStream(), true);

                // El servidor espera el nom del client en la primera lectura.
                sortidaServidor.println(nomUsuari);

                appendLocal("Connexio establerta. Pots començar a escriure.");
                iniciarFilReceptor();
            } catch (UnknownHostException e) {
                mostrarErrorIAturar("No es troba el servidor: " + adreca);
            } catch (IOException e) {
                mostrarErrorIAturar("Connexio fallida: " + e.getMessage());
            }
        }, "client-connect-" + nomUsuari);

        filConnexio.setDaemon(true);
        filConnexio.start();
    }

    private void iniciarFilReceptor() {
        Thread filReceptor = new Thread(() -> {
            try {
                String missatgeServidor;
                while ((missatgeServidor = entradaServidor.readLine()) != null) {
                    appendRemot(missatgeServidor);
                }
            } catch (IOException e) {
                if (!tancant) {
                    appendLocal("[INFO] Connexio amb el servidor tancada.");
                }
            } finally {
                tancarConnexio(false);
            }
        }, "client-receptor-" + nomUsuari);

        filReceptor.setDaemon(true);
        filReceptor.start();
    }

    private void enviarMissatge() {
        String text = campMissatge.getText().trim();
        if (text.isEmpty()) {
            return;
        }

        if (sortidaServidor == null) {
            appendLocal("[WARN] Encara no hi ha connexio amb el servidor.");
            return;
        }

        sortidaServidor.println(text);
        campMissatge.setText("");

        if (text.equalsIgnoreCase("sortir")) {
            tancarConnexio(true);
            dispose();
        }
    }

    private synchronized void tancarConnexio(boolean enviarSortir) {
        if (tancant) {
            return;
        }
        tancant = true;

        try {
            if (enviarSortir && sortidaServidor != null) {
                sortidaServidor.println("sortir");
            }
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (IOException e) {
            appendLocal("[ERROR] Tancant connexio: " + e.getMessage());
        } finally {
            SwingUtilities.invokeLater(() -> {
                campMissatge.setEnabled(false);
                botoEnviar.setEnabled(false);
            });
        }
    }

    private void mostrarErrorIAturar(String missatge) {
        appendLocal("[ERROR] " + missatge);
        SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(
                this,
                missatge,
                "Error de connexio",
                JOptionPane.ERROR_MESSAGE));
        tancarConnexio(false);
    }

    private void appendLocal(String text) {
        append("[" + LocalTime.now().format(FORMAT_HORA) + "] " + text);
    }

    private void appendRemot(String text) {
        append("[" + LocalTime.now().format(FORMAT_HORA) + "] " + text);
    }

    private void append(String text) {
        SwingUtilities.invokeLater(() -> {
            areaMissatges.append(text + System.lineSeparator());
            areaMissatges.setCaretPosition(areaMissatges.getDocument().getLength());
        });
    }
}