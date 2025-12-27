import java.io.*;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Properties;

public class Application {

    private static final String VHD_PATH = readEnvFile("VHD_PATH");
    private static final String LOG_PATH = readEnvFile("LOG_PATH");

    private static String readEnvFile( String envVar){
        try{
            Properties prop = new Properties();
            prop.load(new FileInputStream(".env"));
            String enviromentVar = prop.getProperty(envVar);

            return enviromentVar;

        } catch(IOException exception) {
            writeLog(exception.getMessage());
        }

        return new Exception("Problema ao ler as variaveis de ambiente. Veja se o arquivo existe").toString();
    }


    private static void writeLog(String message, String level) {
        try {
            String timeStamp = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
            String logLine = timeStamp + " [" + level + "] " + message + System.lineSeparator();
            Files.write(
                    Paths.get(LOG_PATH),
                    logLine.getBytes(),
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND
            );
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static void writeLog(String message) {
        writeLog(message, "INFO");
    }

    public static void main(String[] args) {

        writeLog("Iniciando verificação do VHD.");

        try {
            String checkCommand =
                    "Get-Disk | Where-Object { $_.Location -like '*" + VHD_PATH + "*' }";

            ProcessBuilder checkProcessBuilder = new ProcessBuilder(
                    "powershell.exe",
                    "-Command",
                    checkCommand
            );

            Process checkProcess = checkProcessBuilder.start();

            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(checkProcess.getInputStream())
            );

            boolean isMounted = reader.readLine() != null;
            checkProcess.waitFor();

            if (isMounted) {
                writeLog("VHD já está montado: " + VHD_PATH);
            } else {
                writeLog("VHD não está montado. Tentando montar...");

                String mountCommand = "Mount-VHD -Path '" + VHD_PATH + "'";

                ProcessBuilder mountProcessBuilder = new ProcessBuilder(
                        "powershell.exe",
                        "-Command",
                        mountCommand
                );

                Process mountProcess = mountProcessBuilder.start();
                int exitCode = mountProcess.waitFor();

                if (exitCode == 0) {
                    writeLog("VHD montado com sucesso: " + VHD_PATH, "SUCCESS");
                } else {
                    throw new RuntimeException("Falha ao montar o VHD. Código: " + exitCode);
                }
            }

        } catch (Exception e) {
            writeLog("Erro ao montar o VHD: " + e.getMessage(), "ERROR");
        }
    }
}
