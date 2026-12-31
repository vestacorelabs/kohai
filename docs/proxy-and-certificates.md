# Proxy and certificates

Kohai always speaks HTTPS. This page covers the certificate it uses, an organization's own certificate, and a reverse proxy in front of it.

## The local certificate

The installer makes two certificates in `/var/lib/kohai/tls`:

| File | What it is |
|---|---|
| `ca.pem` | A root certificate of this installation, made once and kept |
| `cert.pem` | The server's certificate, RSA-3072, for the name from `kohai domain` and the machine's addresses, signed by that root |

The root's key is not in the data folder: it stays in `/etc/kohai` (`/etc/kohai-public`), readable by root only, so it is not in the container or in any backup. The root signs only this server's names and private network addresses (name constraints), so even its key could not make a certificate for another site. A new name or public address outside them makes a new root, to install again.

Browsers warn about it until the root is trusted. Two ways to trust it:

- **Computers.** `sudo kohai cert root` copies the root to the home folder as `kohai-root.crt` (`kohai-public-root.crt` for a public network). On Windows, double-click it and put it in Trusted Root Certification Authorities. The same file downloads from Settings, Certificate and proxy.
- **Phones with the app.** The app trusts the server by the certificate's fingerprint, which it gets from the QR code it scans or from the network announcement. Nothing to install.

`kohai cert` shows which names the certificate covers, until when, and its fingerprint. `kohai repair` renews it.

### Post-quantum key exchange

Every HTTPS connection to Kohai uses a hybrid key exchange of ML-KEM (FIPS 203) with an elliptic curve: `X25519MLKEM768`, `SecP256r1MLKEM768` or `SecP384r1MLKEM1024`, over TLS 1.3. A connection recorded today cannot be opened later with a quantum computer. A client that offers only the classical exchange, or only TLS 1.2, is refused. The log shows the list when the server starts:

```bash
kohai logs | grep "key exchange"
```

| Client | Post-quantum by default from |
|---|---|
| Chrome, Edge | 131 |
| Firefox | 132 on computers, 145 on Android |
| Safari | iOS, iPadOS and macOS 26 |
| The Kohai app | Every Android version it runs on (it brings its own TLS library) |

An organization with older browsers can let the classical exchange in again, after the post-quantum ones:

```bash
echo "KOHAI_TLS_CLASSIC=1" | sudo tee -a ~/kohai/.env
sudo kohai restart
```

Remove the line and restart to go back. A proxy in front of Kohai has to offer `X25519MLKEM768` to Kohai too (nginx with OpenSSL 3.5 does by default), and what reaches the browsers is the proxy's own choice.

What is stored is safe against a quantum computer as it is: AES-256-GCM for encrypted backups and for the app's data on the phone, Argon2id for passwords, and random 256-bit session tokens. A quantum computer halves the strength of a symmetric key, and 128 bits is still out of reach. The certificate's signature (RSA or ECDSA) is not post-quantum: browsers do not accept post-quantum certificates yet, and a signature can only be forged live, not later from a recording.

The image build stops on an OpenSSL older than 3.5.

## The organization's own certificate

### From the organization's authority (AD CS)

```bash
sudo kohai domain kb.example.com
sudo kohai cert request
```

The second command prints a certificate request. The key stays on the machine. Paste all of it, the `BEGIN` and `END` lines too, into the authority's page (AD CS: Request a certificate, advanced, template Web Server), download the result as Base 64, put it in the home folder and run:

```bash
sudo kohai cert ~/certnew.cer
```

### Made elsewhere

```bash
sudo kohai cert kb.pem kb.key
```

Both PEM. The key is checked against the certificate. The installer never replaces an organization's certificate with a local one, and warns 30 days before it expires. A certificate can also be uploaded in Settings, Certificate and proxy.

`sudo kohai cert local` goes back to the local certificate, with the same root as before.

## A public certificate (Let's Encrypt)

For a server that people open from the internet, most of all a public network. The certificate is free, every browser and phone already trusts it, and it renews by itself about a month before it ends. Nothing is installed on anyone's device.

```bash
sudo kohai-public domain net.example.org      # the name, if it was not given at install
sudo kohai-public cert public                 # or: sudo kohai-public cert public you@example.org
```

At a first install: `sudo ./install.sh --public --domain net.example.org --cert-public`. An install in a terminal with no options asks about it after the name. The same commands work for an organization (`kohai`).

What it needs:

| What | Why |
|---|---|
| A DNS record: the name to this machine's address | Let's Encrypt gives a certificate only for a name that reaches the machine |
| Port 80 open from the internet | Let's Encrypt checks the name there, over plain HTTP. Everything else on port 80 is sent on to HTTPS |
| Port 443 open from the internet | The site |

The install checks before it changes anything: that the name's record points to this machine (a warning when it does not, because a record may be on its way), and that ports 80 and 443 are free on the machine (it stops when another program holds one, and names it). Whether the two ports reach the machine from the internet cannot be seen from inside: that is the firewall's side, and the router's when there is one.

How it works: a small proxy (Caddy) is installed with Kohai, in a container of its own. It answers on 80 and 443, fetches the certificate and renews it, and passes every request to Kohai over HTTPS, checked against Kohai's own local root. The proxy's port takes a post-quantum key exchange only, like Kohai's own (`KOHAI_TLS_CLASSIC=1` opens both). Kohai takes the person's address from this proxy only. People open the name with no port. Kohai's own port (8453 for a public network) keeps working with the local certificate.

| What | Command |
|---|---|
| Where it stands: the kind, until when, and when it has not arrived, why | `sudo kohai-public cert` |
| Included in the health check | `sudo kohai-public check` |
| The proxy's own lines | `sudo kohai-public logs proxy` |
| Another name | `sudo kohai-public domain other.example.org`: the record first, then the command. A new certificate arrives by itself |
| The machine's address changed | Only the DNS record changes. The certificate stays |
| Back to the certificate made here | `sudo kohai-public cert local` |

When the certificate has not arrived a minute after the install, the install still finishes and says so. The proxy keeps trying by itself, so after the record or the port is fixed nothing needs to be run again. The usual reasons: the record is not there yet, or port 80 does not reach the machine.

One certificate at a time: with the public certificate on, the organization's own certificate (`cert FILE KEY`) and an outside proxy (`proxy ADDRESS`) are refused, and each message says what to turn off first. What Let's Encrypt gave is kept in the data folder (`acme`), also through `reinstall`, because asking for the same certificate again and again is limited there.

Not for a server that the internet cannot reach (an organization's network, a lab at home): without port 80 from the internet no certificate is given. There the local certificate or the organization's own is the way.

## A proxy in front

A proxy lets people open the name without a port, for example `https://kb.example.com`. Kohai makes the proxy's files itself, with the same certificate it uses, so browsers, phones and printed QR stickers keep working.

### DNS

One record for the name, pointing to the proxy. When a record to the Kohai machine stays too, DNS answers with both in turn, and part of the visits reach the wrong address.

### On the Kohai machine

```bash
sudo kohai proxy 192.0.2.10
```

The address is the proxy machine's. Several addresses go with commas, and a port other than 443 comes after: `sudo kohai proxy 192.0.2.10 8444`. When the server has no name yet, `sudo kohai domain NAME` comes first.

The command:

- points the links in emails, the QR codes and the network announcement to the proxy,
- writes the proxy's address in Settings, Certificate and proxy, "Proxy in front of the server". Only from that address does the server read the person's real address from `X-Forwarded-For`, so the sign-in lockout counts per person,
- makes `~/kohai-proxy.zip`: the certificate and its key, the nginx settings, `setup.sh`, and `NPM.txt` with the values for Nginx Proxy Manager.

The ZIP holds the certificate's key. Copy it to the proxy machine and delete it from the Kohai machine afterwards. The same ZIP downloads from Settings, Certificate and proxy, with the administrator's password.

### Plain nginx

On the proxy machine, with the ZIP in the home folder:

```bash
cd ~
rm -rf ~/kohai-proxy
unzip -q ~/kohai-proxy.zip -d ~
cd ~/kohai-proxy
sudo ./setup.sh
```

`setup.sh` installs nginx when it is missing, copies the certificate to `/etc/nginx/kohai` and the settings to `/etc/nginx/conf.d/kohai.conf`, checks them with `nginx -t` and reloads. Port 80 redirects to HTTPS, uploads up to 2 GB pass, and nginx checks Kohai's certificate against the local root, so the hop between them is encrypted and verified.

### Nginx Proxy Manager

Nginx Proxy Manager writes nginx's files itself, so it takes no script. `NPM.txt` in the ZIP has every value ready:

1. Certificates, Add Certificate, Custom: `kohai.key` as the key, `kohai.crt` as the certificate. Intermediate Certificate stays empty, since `kohai.crt` holds the chain.
2. Proxy Hosts, Add Proxy Host: the name, scheme **https**, the Kohai machine's address, port 8443.
3. SSL: the certificate from step 1, Force SSL and HTTP/2 on. HSTS stays off on an internal network.
4. Advanced: the lines from `npm-advanced.txt`, so large videos pass:

```nginx
client_max_body_size 2100m;
proxy_request_buffering off;
proxy_read_timeout 600s;
proxy_send_timeout 600s;
```

### Another proxy or load balancer

Write its addresses in Settings, Certificate and proxy, "Proxy in front of the server". The proxy talks HTTPS to port 8443; the local certificate is fine there. The proxy has to offer a post-quantum key exchange to Kohai (see [Post-quantum key exchange](#post-quantum-key-exchange)). From any address not listed, `X-Forwarded-For` is ignored.

### After a change

| Change | What to do |
|---|---|
| A new certificate, or a new name | The proxy's files are made again by themselves. Run `setup.sh` again on the nginx machine, or upload the new certificate in Nginx Proxy Manager. Until then the proxy answers with an error |
| The proxy moved | `sudo kohai proxy NEW-ADDRESS`, and update the DNS record |
| No proxy any more | `sudo kohai proxy off`, and point the DNS record back to the Kohai machine |
| A fixed address with a port was set in Settings, Site address | Remove the port from it, and print new stickers |
