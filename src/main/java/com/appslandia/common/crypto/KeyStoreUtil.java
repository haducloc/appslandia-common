// Licensed under the MIT License.
// See LICENSE file in the project root for details.

package com.appslandia.common.crypto;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.AclEntry;
import java.nio.file.attribute.AclFileAttributeView;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.PosixFileAttributeView;
import java.nio.file.attribute.PosixFilePermission;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.security.KeyStore.Entry;
import java.security.KeyStore.Entry.Attribute;
import java.security.KeyStore.ProtectionParameter;
import java.security.PrivateKey;
import java.security.cert.Certificate;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.Set;

import javax.crypto.SecretKey;

import com.appslandia.common.base.InitializingObject;
import com.appslandia.common.utils.Arguments;
import com.appslandia.common.utils.Asserts;
import com.appslandia.common.utils.ObjectUtils;

/**
 *
 * @author Loc Ha
 *
 */
public class KeyStoreUtil extends InitializingObject {

  // Stores symmetric keys (e.g., AES, DES), private keys, and passwords with
  // strong protection.
  public static final String TYPE_JCEKS = "JCEKS";

  // Stores private keys, public certificates, and certificate chains for SSL/TLS
  // in Java applications.
  public static final String TYPE_JKS = "JKS";

  // Cross-platform format for storing private keys with associated public
  // certificates and certificate chains.
  public static final String TYPE_PKCS12 = "PKCS12";

  protected String type, provider;
  protected KeyStore impl;

  public KeyStoreUtil() {
  }

  public KeyStoreUtil(String type) {
    this.type = type;
  }

  public KeyStoreUtil(String type, String provider) {
    this.type = type;
    this.provider = provider;
  }

  @Override
  protected void init() throws Exception {
    Asserts.notNull(type, "type is required.");

    KeyStore impl;

    if (provider == null) {
      impl = KeyStore.getInstance(type);
    } else {
      impl = KeyStore.getInstance(type, provider);
    }

    impl.load(null, null);
    this.impl = impl;
  }

  public void load(InputStream in, char[] password) throws CryptoException, IOException {
    initialize();

    try {
      impl.load(in, password);

    } catch (GeneralSecurityException ex) {
      throw new CryptoException(ex);
    }
  }

  public void load(String fileName, char[] password) throws CryptoException, IOException {
    try (var fis = new FileInputStream(fileName)) {
      load(fis, password);
    }
  }

  public void save(OutputStream out, char[] password) throws CryptoException, IOException {
    initialize();

    try {
      impl.store(out, password);

    } catch (GeneralSecurityException ex) {
      throw new CryptoException(ex);
    }
  }

  /**
   * Saves the keystore using an atomic file replacement. Existing file permissions are preserved when supported.
   */
  public void save(String fileName, char[] password) throws CryptoException, IOException {
    Arguments.notNull(fileName, "fileName is required.");
    initialize();

    var destination = Path.of(fileName).toAbsolutePath().normalize();
    var parent = destination.getParent();

    if (parent == null) {
      throw new IOException("Key-store destination must have a parent directory.");
    }

    var permissions = existingPermissions(destination);
    Path temporary = null;
    Throwable failure = null;

    try {
      // Create a sibling temporary file.
      var posix = Files.getFileAttributeView(parent, PosixFileAttributeView.class);

      if (posix != null) {
        temporary = Files.createTempFile(parent, ".keystore-", ".tmp",
            PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")));
      } else {
        temporary = Files.createTempFile(parent, ".keystore-", ".tmp");
      }

      // Preserve the existing ACL before writing sensitive data.
      if (permissions != null && permissions.acl() != null) {
        var acl = Files.getFileAttributeView(temporary, AclFileAttributeView.class, LinkOption.NOFOLLOW_LINKS);

        if (acl == null) {
          throw new IOException("Cannot preserve the existing key-store ACL on the temporary file.");
        }

        acl.setAcl(permissions.acl());
      }

      // Write and synchronize the new keystore.
      try (var out = new FileOutputStream(temporary.toFile())) {
        save(out, password);
        out.flush();

        if (permissions != null && permissions.posix() != null) {
          Files.setPosixFilePermissions(temporary, permissions.posix());
        }

        out.getFD().sync();
      }

      // Atomically publish the completed file.
      try {
        Files.move(temporary, destination, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);

      } catch (AtomicMoveNotSupportedException ex) {
        throw new IOException("Atomic replacement is not supported for key-store destination: " + destination, ex);
      }

      temporary = null;

    } catch (Exception | Error ex) {
      failure = ex;
      throw ex;

    } finally {
      // Remove an unpublished temporary file.
      if (temporary != null) {
        try {
          Files.deleteIfExists(temporary);

        } catch (IOException cleanupEx) {
          if (failure != null) {
            failure.addSuppressed(cleanupEx);
          } else {
            throw cleanupEx;
          }
        }
      }
    }
  }

  private static ExistingPermissions existingPermissions(Path destination) throws IOException {
    try {
      var attributes = Files.readAttributes(destination, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);

      if (!attributes.isRegularFile()) {
        throw new IOException(
            "Key-store destination must be a regular file, not a directory or symbolic link: " + destination);
      }

      var posix = Files.getFileAttributeView(destination, PosixFileAttributeView.class, LinkOption.NOFOLLOW_LINKS);

      var acl = Files.getFileAttributeView(destination, AclFileAttributeView.class, LinkOption.NOFOLLOW_LINKS);

      return new ExistingPermissions((posix == null) ? null : Set.copyOf(posix.readAttributes().permissions()),
          (acl == null) ? null : List.copyOf(acl.getAcl()));

    } catch (NoSuchFileException ex) {
      return null;
    }
  }

  private record ExistingPermissions(Set<PosixFilePermission> posix, List<AclEntry> acl) {
  }

  public Enumeration<String> getEntries() throws CryptoException, IOException {
    initialize();

    try {
      return impl.aliases();

    } catch (GeneralSecurityException ex) {
      throw new CryptoException(ex);
    }
  }

  public boolean containsEntry(String alias) throws CryptoException, IOException {
    initialize();

    try {
      return impl.containsAlias(alias);

    } catch (GeneralSecurityException ex) {
      throw new CryptoException(ex);
    }
  }

  public void removeEntry(String alias) throws CryptoException, IOException {
    initialize();

    try {
      impl.deleteEntry(alias);

    } catch (GeneralSecurityException ex) {
      throw new CryptoException(ex);
    }
  }

  public <E extends Entry> E getEntry(String alias, char[] entryPassword) throws CryptoException, IOException {
    var protection = (entryPassword != null) ? new KeyStore.PasswordProtection(entryPassword) : null;

    try {
      return getEntry(alias, protection);

    } finally {
      CryptoUtils.destroy(protection);
    }
  }

  public <E extends Entry> E getEntry(String alias, ProtectionParameter protectionParameter)
      throws CryptoException, IOException {
    initialize();

    try {
      var entry = impl.getEntry(alias, protectionParameter);
      return ObjectUtils.cast(entry);

    } catch (GeneralSecurityException ex) {
      throw new CryptoException(ex);
    }
  }

  public KeyStoreUtil setEntry(String alias, SecretKey key, Set<Attribute> attributes, char[] entryPassword)
      throws CryptoException, IOException {
    var protection = (entryPassword != null) ? new KeyStore.PasswordProtection(entryPassword) : null;

    try {
      return setEntry(alias, key, attributes, protection);

    } finally {
      CryptoUtils.destroy(protection);
    }
  }

  public KeyStoreUtil setEntry(String alias, SecretKey key, Set<Attribute> attributes,
      ProtectionParameter protectionParameter) throws CryptoException, IOException {
    initialize();

    try {
      if (attributes == null) {
        attributes = Collections.emptySet();
      }

      impl.setEntry(alias, new KeyStore.SecretKeyEntry(key, attributes), protectionParameter);

      return this;

    } catch (GeneralSecurityException ex) {
      throw new CryptoException(ex);
    }
  }

  public KeyStoreUtil setEntry(String alias, PrivateKey privateKey, Certificate[] certificateChain,
      Set<Attribute> attributes, char[] entryPassword) throws CryptoException, IOException {
    var protection = (entryPassword != null) ? new KeyStore.PasswordProtection(entryPassword) : null;

    try {
      return setEntry(alias, privateKey, certificateChain, attributes, protection);

    } finally {
      CryptoUtils.destroy(protection);
    }
  }

  public KeyStoreUtil setEntry(String alias, PrivateKey privateKey, Certificate[] certificateChain,
      Set<Attribute> attributes, ProtectionParameter protectionParameter) throws CryptoException, IOException {
    initialize();

    try {
      if (attributes == null) {
        attributes = Collections.emptySet();
      }

      impl.setEntry(alias, new KeyStore.PrivateKeyEntry(privateKey, certificateChain, attributes), protectionParameter);

      return this;

    } catch (GeneralSecurityException ex) {
      throw new CryptoException(ex);
    }
  }

  public KeyStoreUtil setEntry(String alias, Certificate trustedCert, Set<Attribute> attributes, char[] entryPassword)
      throws CryptoException, IOException {
    Arguments.isTrue(entryPassword == null, "Trusted certificate entries do not support entry passwords.");

    return setEntry(alias, trustedCert, attributes, (ProtectionParameter) null);
  }

  public KeyStoreUtil setEntry(String alias, Certificate trustedCert, Set<Attribute> attributes,
      ProtectionParameter protectionParameter) throws CryptoException, IOException {
    initialize();
    Arguments.isTrue(protectionParameter == null, "Trusted certificate entries do not support protection parameters.");

    try {
      if (attributes == null) {
        attributes = Collections.emptySet();
      }

      impl.setEntry(alias, new KeyStore.TrustedCertificateEntry(trustedCert, attributes), null);

      return this;

    } catch (GeneralSecurityException ex) {
      throw new CryptoException(ex);
    }
  }

  public String getType() {
    initialize();
    return type;
  }

  public KeyStoreUtil setType(String type) {
    assertNotInitialized();
    this.type = type;
    return this;
  }

  public String getProvider() {
    initialize();
    return provider;
  }

  public KeyStoreUtil setProvider(String provider) {
    assertNotInitialized();
    this.provider = provider;
    return this;
  }
}
