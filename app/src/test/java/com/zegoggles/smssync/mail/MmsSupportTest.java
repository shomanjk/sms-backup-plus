package com.zegoggles.smssync.mail;

import com.fsck.k9.mail.BodyPart;
import com.fsck.k9.mail.internet.BinaryTempFileBody;
import com.fsck.k9.mail.internet.MimeBodyPart;
import com.fsck.k9.mail.internet.TextBody;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

import java.io.OutputStream;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static com.google.common.truth.Truth.assertThat;
import static com.zegoggles.smssync.mail.MmsSupport.getUniqueKey;

@RunWith(RobolectricTestRunner.class)
public class MmsSupportTest {

    @Test public void uniqueKeyShouldBeStable() throws Exception {
        assertThat(getUniqueKey("tr", text("foo"))).isEqualTo(getUniqueKey("tr", text("foo")));
    }

    @Test public void uniqueKeyShouldDependOnTransactionId() throws Exception {
        assertThat(getUniqueKey("tr1", text("foo"))).isNotEqualTo(getUniqueKey("tr2", text("foo")));
    }

    @Test public void uniqueKeyShouldDependOnTextIfTransactionIdIsMissingOrShared() throws Exception {
        assertThat(getUniqueKey(null, text("foo"))).isNotEqualTo(getUniqueKey(null, text("bar")));
        assertThat(getUniqueKey("tr", text("foo"))).isNotEqualTo(getUniqueKey("tr", text("bar")));
    }

    @Test public void uniqueKeyShouldDependOnAttachmentContent() throws Exception {
        assertThat(getUniqueKey(null, image(1))).isEqualTo(getUniqueKey(null, image(1)));
        assertThat(getUniqueKey(null, image(1))).isNotEqualTo(getUniqueKey(null, image(2)));
    }

    @Test public void uniqueKeyShouldWorkWithoutParts() throws Exception {
        assertThat(getUniqueKey(null, Collections.<BodyPart>emptyList())).isNotEmpty();
    }

    private static List<BodyPart> text(String text) throws Exception {
        return Arrays.<BodyPart>asList(new MimeBodyPart(new TextBody(text), "text/plain"));
    }

    private static List<BodyPart> image(int content) throws Exception {
        BinaryTempFileBody.setTempDirectory(RuntimeEnvironment.application.getCacheDir());
        BinaryTempFileBody body = new BinaryTempFileBody("base64");
        OutputStream out = body.getOutputStream();
        out.write(content);
        out.close();
        return Arrays.<BodyPart>asList(new MimeBodyPart(body, "image/jpeg"));
    }
}
