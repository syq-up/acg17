package com.shiyq.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MangaArchiveProcessorTest {

    @TempDir
    Path stagingDirectory;

    private final MangaArchiveProcessor processor = new MangaArchiveProcessor();

    @Test
    void extractsStoredEntryWithDataDescriptor() throws Exception {
        byte[] content = storedArchive();
        Path archive = Files.write(stagingDirectory.resolve("upload.zip"), content);
        Path target = stagingDirectory.resolve("manga");

        processor.extractManga(archive.toFile(), target.toFile());

        Path page = target.resolve("1/1.png");
        assertArrayEquals(Arrays.copyOfRange(content, 38, 106), Files.readAllBytes(page));
        try (var files = Files.list(stagingDirectory)) {
            assertEquals(2L, files.count());
        }
    }

    @ParameterizedTest
    @CsvSource({"16, CRC", "24, 大小"})
    void rejectsIncorrectCrcOrSizeAndCleansTemporaryFiles(int fieldOffset, String message) throws Exception {
        byte[] archive = storedArchive();
        ByteBuffer buffer = ByteBuffer.wrap(archive).order(ByteOrder.LITTLE_ENDIAN);
        int centralDirectoryOffset = buffer.getInt(archive.length - 6);
        archive[centralDirectoryOffset + fieldOffset] ^= 1;

        IOException exception = assertRejectedAndCleaned(archive);

        assertTrue(exception.getMessage().contains(message));
    }

    @Test
    void rejectsTruncatedArchiveAndCleansTemporaryFiles() throws Exception {
        byte[] archive = storedArchive();

        assertRejectedAndCleaned(Arrays.copyOf(archive, archive.length - 22));
    }

    private IOException assertRejectedAndCleaned(byte[] content) throws Exception {
        Path archive = Files.write(stagingDirectory.resolve("upload.zip"), content);
        Path target = stagingDirectory.resolve("manga");

        IOException exception = assertThrows(IOException.class,
                () -> processor.extractManga(archive.toFile(), target.toFile()));

        try (var files = Files.list(stagingDirectory)) {
            assertEquals(List.of(archive), files.toList());
        }
        return exception;
    }

    private byte[] storedArchive() {
        return Base64.getDecoder().decode(
                "UEsDBBQACAgAACKqhV0AAAAAAAAAAAAAAAAIAAAAMDAwMS5wbmeJUE5HDQoaCgAAAA1JSERS"
                        + "AAAAAQAAAAEIBAAAALUcDAIAAAALSURBVHjaY/z/HwAC6wH1aXZfZQAAAABJRU5ErkJgglBL"
                        + "BwgjZ8k3RAAAAEQAAABQSwECPwMUAAgIAAAiqoVdI2fJN0QAAABEAAAACAAJAAAAAAAAAAAA"
                        + "tIEAAAAAMDAwMS5wbmdVVAUAA9EOFGtQSwUGAAAAAAEAAQA/AAAAegAAAAAA");
    }
}
