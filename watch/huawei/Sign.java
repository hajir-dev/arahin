import com.ohos.hapsigntool.HapSignTool;
import java.io.*;
import java.nio.file.*;
import java.security.KeyStore;
import java.util.*;

/** Signs the Huawei packages. The password is typed here, so it never appears in a command line or a file. */
class Sign {
    public static void main(String[] args) throws Exception {
        String material = args[0], out = args[1];
        var console = System.console();
        boolean terminal = console != null && console.isTerminal();
        char[] password = terminal ? console.readPassword("Kata sandi keystore: ")
            : Objects.requireNonNullElse(new BufferedReader(new InputStreamReader(System.in)).readLine(), "").toCharArray();

        KeyStore store = KeyStore.getInstance("PKCS12");
        try (var in = Files.newInputStream(Path.of(material, "arahin-watch.p12"))) {
            store.load(in, password);
        } catch (IOException e) { fail("Keystore tidak bisa dibuka. Periksa kata sandinya."); }
        List<String> keys = new ArrayList<>();
        for (String alias : Collections.list(store.aliases())) if (store.isKeyEntry(alias)) keys.add(alias);
        if (keys.size() != 1) fail("Keystore harus berisi tepat satu kunci, ditemukan " + keys.size() + ".");

        // A watch in debug mode only takes a HAP that holds one signed .bin. AppGallery takes ordinary HAP and APP files.
        List<String> types = args.length > 2 && args[2].equals("debug") ? List.of("bin") : List.of("hap", "app");
        for (String type : types) {
            String form = type.equals("bin") ? "bin" : "zip";
            Path input = Path.of(out, "Arahin-Huawei-unsigned." + type), signed = Path.of(out, "Arahin-Huawei-signed." + type);
            Path part = Path.of(out, "Arahin-Huawei-part." + type);
            Files.deleteIfExists(signed);
            boolean ok = HapSignTool.processCmd(new String[] {"sign-app", "-mode", "localSign", "-signAlg", "SHA256withECDSA",
                "-keyAlias", keys.get(0), "-keyPwd", new String(password), "-keystorePwd", new String(password),
                "-keystoreFile", material + "/arahin-watch.p12", "-appCertFile", material + "/arahin-watch.cer",
                "-profileFile", material + "/arahin-watch.p7b", "-inForm", form, "-inFile", input.toString(), "-outFile", part.toString()});
            // hap-sign-tool cannot verify a .bin, so only its content and embedded profile are compared.
            if (type.equals("bin")) ok = ok && holds(Files.readAllBytes(part), Files.readAllBytes(input), Files.readAllBytes(Path.of(material, "arahin-watch.p7b")));
            else {
                Path check = Files.createTempDirectory("arahin-sign");
                ok = ok && HapSignTool.processCmd(new String[] {"verify-app", "-inFile", part.toString(),
                    "-outCertChain", check + "/chain.cer", "-outProfile", check + "/profile.p7b"});
                ok = ok && Files.mismatch(check.resolve("profile.p7b"), Path.of(material, "arahin-watch.p7b")) == -1;
            }
            if (!ok) { Files.deleteIfExists(part); fail("Tanda tangan " + input.getFileName() + " gagal."); }
            Files.move(part, signed, StandardCopyOption.REPLACE_EXISTING);
            System.out.println((type.equals("bin") ? "Ditandatangani: " : "Ditandatangani dan diverifikasi: ") + signed);
        }
    }

    static boolean holds(byte[] signed, byte[] content, byte[] profile) {
        var text = java.nio.charset.StandardCharsets.ISO_8859_1;
        return signed.length > content.length && Arrays.equals(signed, 0, content.length, content, 0, content.length)
            && new String(signed, content.length, signed.length - content.length, text).contains(new String(profile, text));
    }

    static void fail(String reason) { System.err.println(reason); System.exit(1); }
}
