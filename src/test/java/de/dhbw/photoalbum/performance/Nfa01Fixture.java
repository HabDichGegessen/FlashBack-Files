package de.dhbw.photoalbum.performance;

import de.dhbw.photoalbum.application.usecase.AddPhotoUseCase;
import de.dhbw.photoalbum.application.usecase.CreateAlbumUseCase;
import de.dhbw.photoalbum.application.usecase.Result;
import de.dhbw.photoalbum.domain.Album;
import de.dhbw.photoalbum.domain.AlbumId;
import de.dhbw.photoalbum.infrastructure.DataDirectory;
import de.dhbw.photoalbum.infrastructure.FileAlbumRepository;
import de.dhbw.photoalbum.infrastructure.FileImageInspector;
import de.dhbw.photoalbum.infrastructure.FilePhotoRepository;
import de.dhbw.photoalbum.infrastructure.FilePhotoStorage;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;

/**
 * Testdaten für die Messung von NFA-01 (TESTING.md Abschnitt 7, #73): ein Album mit {@link Album#MAX_PHOTOS}
 * JPEG-Fotos nach A-10 (12 Megapixel, je etwa 4 MB). Die Fotos kommen wie in der App über {@link AddPhotoUseCase}
 * ins Album, also mit Prüfung und Bildkopie.
 *
 * <p>Kein JUnit-Test: Die Daten belegen rund 800 MB und werden nur für die Messung von Hand erzeugt. Der Datenordner
 * hängt an {@code user.home} (A-12); deshalb mit {@code -Duser.home=<leerer Ordner>} starten. Existiert der
 * Datenordner schon, bricht das Programm ab, damit vorhandene Alben unberührt bleiben.
 */
public final class Nfa01Fixture {

    static final String ALBUM_NAME = "NFA-01";
    private static final int WIDTH = 4032;
    private static final int HEIGHT = 3024;
    /** Rauschen und Qualität so gewählt, dass ein Foto etwa 4 MB groß ist (A-10). */
    private static final int NOISE = 24;
    private static final float JPEG_QUALITY = 0.85f;

    private Nfa01Fixture() {
    }

    public static void main(String[] args) throws IOException {
        Path home = Path.of(System.getProperty("user.home"));
        Path dataDirectory = DataDirectory.forCurrentSystem();
        if (Files.exists(dataDirectory)) {
            throw new IllegalStateException("Datenordner existiert schon: " + dataDirectory
                    + " - bitte mit -Duser.home=<leerer Ordner> starten");
        }
        Path images = Files.createDirectories(home.resolve("nfa01-images"));

        FileAlbumRepository albums = new FileAlbumRepository(dataDirectory);
        FilePhotoStorage storage = new FilePhotoStorage(dataDirectory);
        AlbumId albumId = ((Result.Ok<AlbumId>) new CreateAlbumUseCase(albums).execute(ALBUM_NAME)).value();
        AddPhotoUseCase addPhoto = new AddPhotoUseCase(albums, new FilePhotoRepository(dataDirectory),
                new FileImageInspector(), storage);

        long totalBytes = 0;
        for (int i = 1; i <= Album.MAX_PHOTOS; i++) {
            Path file = images.resolve(String.format("photo-%03d.jpg", i));
            writeJpeg(photo(i), file);
            totalBytes += Files.size(file);
            Result<?> result = addPhoto.execute(albumId, file);
            if (!result.isOk()) {
                throw new IllegalStateException(file + ": " + result);
            }
        }
        System.out.printf("NFA-01 fixture: album=%s photos=%d averageMB=%.2f data=%s%n", albumId,
                Album.MAX_PHOTOS, totalBytes / (double) Album.MAX_PHOTOS / (1024 * 1024), dataDirectory);
    }

    /** Farbverlauf mit Rauschen; der Startwert macht jedes Foto inhaltlich verschieden (Duplikatregel, A-05). */
    private static BufferedImage photo(int seed) {
        Random random = new Random(seed);
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        int[] pixels = ((DataBufferInt) image.getRaster().getDataBuffer()).getData();
        for (int y = 0; y < HEIGHT; y++) {
            for (int x = 0; x < WIDTH; x++) {
                int red = x * 255 / WIDTH;
                int green = y * 255 / HEIGHT;
                int noise = random.nextInt(2 * NOISE + 1) - NOISE;
                pixels[y * WIDTH + x] = clamp(red + noise) << 16 | clamp(green + noise) << 8
                        | clamp((red + green) / 2 + noise);
            }
        }
        return image;
    }

    private static int clamp(int value) {
        return Math.max(0, Math.min(255, value));
    }

    private static void writeJpeg(BufferedImage image, Path file) throws IOException {
        ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
        ImageWriteParam param = writer.getDefaultWriteParam();
        param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
        param.setCompressionQuality(JPEG_QUALITY);
        try (ImageOutputStream out = ImageIO.createImageOutputStream(file.toFile())) {
            writer.setOutput(out);
            writer.write(null, new IIOImage(image, null, null), param);
        } finally {
            writer.dispose();
        }
    }
}
