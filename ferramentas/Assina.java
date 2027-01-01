import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.AclEntry;
import java.nio.file.attribute.AclEntryPermission;
import java.nio.file.attribute.AclEntryType;
import java.nio.file.attribute.AclFileAttributeView;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.Instant;
import java.util.Base64;
import java.util.EnumSet;
import java.util.HexFormat;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipFile;

/**
 * Assina as versões do PaivaSky para a atualização automática. Só usa o próprio Java.
 *
 * java ferramentas/Assina.java chave <guardar em> <chave pública em>     uma vez só, na máquina de quem publica
 * java ferramentas/Assina.java folha <chave> <minecraft> <arquivos .jar>  a cada versão; anexe os dois arquivos que saem à release
 */
public class Assina {
    public static void main(String[] a) throws Exception {
        if (a.length == 3 && a[0].equals("chave")) key(Path.of(a[1]), Path.of(a[2]));
        else if (a.length >= 4 && a[0].equals("folha")) sheet(a);
        else System.out.println("Uso: chave <guardar em> <chave pública em>  |  folha <chave> <minecraft> <arquivos .jar>");
    }

    private static void key(Path secret, Path open) throws Exception {
        if (Files.exists(secret)) {
            System.out.println("Já existe uma chave em " + secret + ". Nada foi mudado: trocar a chave deixa as versões antigas sem atualização.");
            return;
        }
        KeyPair k = KeyPairGenerator.getInstance("Ed25519").generateKeyPair();
        Files.createDirectories(secret.toAbsolutePath().getParent());
        mine(secret);
        Files.writeString(secret, Base64.getEncoder().encodeToString(k.getPrivate().getEncoded()));
        Files.writeString(open, Base64.getEncoder().encodeToString(k.getPublic().getEncoded()));
        System.out.println("Chave guardada em " + secret + ". Faça uma cópia dela em um lugar seguro e não mande para ninguém.");
    }

    /** Cria o arquivo vazio que só o dono lê, antes de escrever a chave nele. */
    private static void mine(Path file) throws Exception {
        Files.createFile(file); // falha se alguém o criou no meio
        AclFileAttributeView windows = Files.getFileAttributeView(file, AclFileAttributeView.class);
        if (windows != null) windows.setAcl(List.of(AclEntry.newBuilder().setType(AclEntryType.ALLOW).setPrincipal(windows.getOwner()).setPermissions(EnumSet.allOf(AclEntryPermission.class)).build()));
        else Files.setPosixFilePermissions(file, PosixFilePermissions.fromString("rw-------"));
    }

    private static void sheet(String[] a) throws Exception {
        var secret = KeyFactory.getInstance("Ed25519").generatePrivate(new PKCS8EncodedKeySpec(Base64.getDecoder().decode(Files.readString(Path.of(a[1])).strip())));
        long now = Instant.now().getEpochSecond();
        StringBuilder all = new StringBuilder("{\"id\":\"paivapack\",\"number\":" + now + ",\"until\":" + (now + 400L * 86_400) + ",\"files\":[");
        Path folder = null;
        for (int i = 3; i < a.length; i++) {
            Path jar = Path.of(a[i]).toAbsolutePath();
            Matcher name = Pattern.compile("PaivaSky-(Completa|Basica)-(.+)\\.jar").matcher(jar.getFileName().toString());
            if (!name.matches()) throw new IllegalArgumentException("Nome inesperado: " + jar.getFileName());
            String mod;
            try (ZipFile zip = new ZipFile(jar.toFile()); InputStream in = zip.getInputStream(zip.getEntry("fabric.mod.json"))) {
                mod = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
            if (!find(mod, "version").equals(name.group(2)) || !find(mod, "id").equals("paivapack")) throw new IllegalArgumentException("A versão de dentro não é a do nome: " + jar.getFileName());
            String loader = find(mod, "fabricloader").replaceAll("[^0-9.]", ""), java = find(mod, "java").replaceAll("[^0-9]", "");
            if (!loader.matches("\\d\\.\\d{1,2}\\.\\d{1,2}") || !java.matches("\\d{2}")) throw new IllegalArgumentException("Fabric ou Java inesperado: " + loader + ", " + java);
            if (i > 3) all.append(',');
            all.append("{\"edition\":\"").append(name.group(1)).append("\",\"version\":\"").append(name.group(2)).append("\",\"minecraft\":[\"").append(a[2]).append("\"],\"loader\":\"")
                    .append(loader).append("\",\"java\":").append(java).append(",\"name\":\"").append(jar.getFileName())
                    .append("\",\"size\":").append(Files.size(jar)).append(",\"sha256\":\"").append(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(jar)))).append("\"}");
            folder = jar.getParent();
        }
        byte[] json = all.append("]}").toString().getBytes(StandardCharsets.UTF_8);
        Signature s = Signature.getInstance("Ed25519");
        s.initSign(secret);
        s.update(json);
        Files.write(folder.resolve("atualizacao.json"), json);
        Files.writeString(folder.resolve("atualizacao.assinatura"), Base64.getEncoder().encodeToString(s.sign()));
        System.out.println("Prontos em " + folder + ": atualizacao.json e atualizacao.assinatura");
    }

    private static String find(String json, String name) {
        Matcher m = Pattern.compile("\"" + name + "\"\\s*:\\s*\"([^\"]*)\"").matcher(json);
        if (!m.find()) throw new IllegalArgumentException("Falta " + name);
        // O Gradle escreve ">=" com códigos, e os números deles entravam na versão
        return Pattern.compile("\\\\u([0-9a-fA-F]{4})").matcher(m.group(1)).replaceAll(c -> Matcher.quoteReplacement(String.valueOf((char) Integer.parseInt(c.group(1), 16))));
    }
}
