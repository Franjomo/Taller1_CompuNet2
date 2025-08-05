package clase1.server;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

public class Main {

    public void init() throws IOException {
        ServerSocket server = new ServerSocket(8080);
        var isAlive = true;
        while (isAlive) {
            System.out.println("Esperando cliente...");
            var socket = server.accept();
            System.out.println("¡Cliente conectado!");
            dispatchWorker(socket);
        }
    }

    public void dispatchWorker(Socket socket){
        new Thread(
                ()->{
                    try {
                        handleRequest(socket);
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                }
        ).start();
    }

    public void handleRequest(Socket socket) throws Exception {
        var reader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        String line;
        while ((line = reader.readLine()) != null && !line.isEmpty()) {
            if(line.startsWith("GET")){
                var resource = line.split(" ")[1].replace("/", "");
                System.out.println("El cliente esta pidiendo: "+resource);
                //Enviar la response
                sendResponse(socket, resource);
            }
        }
    }
    public void sendResponse(Socket socket, String resource) throws Exception {
        var res = new File("resources/"+resource);

        if(res.exists()){
            var contentType = contentType(resource);

            BufferedOutputStream out = new BufferedOutputStream(socket.getOutputStream());

            if (contentType.equals("text/html")) {
                // Leer contenido como texto
                var fis = new FileInputStream(res);
                var br = new BufferedReader(new InputStreamReader(fis));
                StringBuilder contenido = new StringBuilder();
                String linea;
                while ((linea = br.readLine()) != null) {
                    contenido.append(linea).append("\n");
                }
                var responseBody = contenido.toString();
                var headers = "HTTP/1.1 200 OK\r\n" +
                        "Content-Length: " + responseBody.getBytes(StandardCharsets.UTF_8).length + "\r\n" +
                        "Content-Type: " + contentType + "\r\n" +
                        "Connection: close\r\n\r\n";

                out.write(headers.getBytes(StandardCharsets.UTF_8));
                enviarString(responseBody, out);

                out.close();
            }
            else {
                var fis = new FileInputStream(res);
                long contentLength = res.length();

                var headers = "HTTP/1.1 200 OK\r\n" +
                        "Content-Length: " + contentLength + "\r\n" +
                        "Content-Type: " + contentType + "\r\n" +
                        "Connection: close\r\n\r\n";

                out.write(headers.getBytes(StandardCharsets.UTF_8));
                enviarBytes(fis, out);

                out.close();
            }
        }
        else {
            System.out.println("No se encontro el archivo");
            System.out.println("HTTP/1.0 404 Not Found");
        }

        socket.close();
    }

    private static void enviarString(String line, OutputStream os) throws Exception {
        os.write(line.getBytes(StandardCharsets.UTF_8));
    }

    private static void enviarBytes(InputStream fis, OutputStream os) throws Exception {
        byte[] buffer = new byte[1024];
        int bytes = 0;
        while ((bytes = fis.read(buffer)) != -1) {
            os.write(buffer, 0, bytes);
        }
    }

    private static String contentType(String nombreArchivo) {
        if(nombreArchivo.endsWith(".htm") || nombreArchivo.endsWith(".html")) {
            return "text/html";
        }
        if(nombreArchivo.endsWith(".jpg")) {
            return "image/jpeg";
        }
        if(nombreArchivo.endsWith(".gif")) {
            return "image/gif";
        }
        return "application/octet-stream";
    }

    public static void main(String[] args) throws IOException {
        Main main = new Main();
        main.init();
    }
}