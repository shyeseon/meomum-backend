package com.mumeom.backend.common.storage;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class PhotoStorageServiceTest {

    @Test
    void usesPublicBaseUrlWithEc2RoleCredentials() {
        PhotoStorageService service = new PhotoStorageService(
                "private-bucket", "", "", "ap-northeast-2",
                "https://cdn.example.com/", "", 10
        );
        try {
            assertThat(service.publicUrl("setlogs/user/photo.webp"))
                    .isEqualTo("https://cdn.example.com/setlogs/user/photo.webp");
        } finally {
            service.close();
        }
    }

    @Test
    void rejectsPartialStaticCredentials() {
        assertThatIllegalArgumentException().isThrownBy(() -> new PhotoStorageService(
                "private-bucket", "access-only", "", "ap-northeast-2",
                "https://cdn.example.com", "", 10
        ));
    }
}
