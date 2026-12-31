# the base comes from install.sh: the copy it keeps on this machine (kohai-base:3.13-slim), so an update does not
# depend on Docker Hub answering (it limits anonymous pulls per address, and a whole office may share one address)
ARG BASE=python:3.13-slim
FROM ${BASE}

ENV PYTHONDONTWRITEBYTECODE=1 PYTHONUNBUFFERED=1 PIP_NO_CACHE_DIR=1 PIP_DISABLE_PIP_VERSION_CHECK=1
WORKDIR /srv/kohai

# ffmpeg converts uploaded videos to MP4 that old phones play (app/video.py)
# the base image's own packages are brought up to date too: a kept copy of the base (install.sh) can be weeks old, and
# trivy found fixed OpenSSL, glibc and zstd issues in it
RUN apt-get update && apt-get upgrade -y --no-install-recommends && apt-get install -y --no-install-recommends ffmpeg tzdata && rm -rf /var/lib/apt/lists/*

# HTTPS key exchange is post-quantum (hybrid X25519MLKEM768) only with OpenSSL 3.5 or newer, where it is the
# default. The build stops on an older library instead of quietly falling back to classical key exchange.
RUN python -c "import ssl,sys; v=ssl.OPENSSL_VERSION_INFO; print(ssl.OPENSSL_VERSION); sys.exit(0 if v>=(3,5) else 'OpenSSL 3.5+ needed for post-quantum TLS')"

COPY requirements.txt host-ca.crt ./
# Every package is checked against its hash. pip-audit lists the known vulnerabilities in known-issues.txt and install.sh
# shows them: a new advisory, sometimes with no fixed version yet, does not stop an install.
ARG AUDIT=1
# the machine's trusted certificates (install.sh copies them as host-ca.crt): an HTTPS-inspecting network on the way
# to the package index is trusted as on the machine
RUN if [ -s host-ca.crt ]; then export PIP_CERT=/srv/kohai/host-ca.crt REQUESTS_CA_BUNDLE=/srv/kohai/host-ca.crt SSL_CERT_FILE=/srv/kohai/host-ca.crt; fi \
 && pip install --require-hashes -r requirements.txt \
 && if [ "$AUDIT" = "1" ]; then python -m venv /tmp/audit && /tmp/audit/bin/pip install -q pip-audit \
      && /tmp/audit/bin/pip-audit -r requirements.txt --progress-spinner off >known-issues.txt || [ -s known-issues.txt ] || echo "pip-audit did not run" >known-issues.txt; rm -rf /tmp/audit; fi \
 && python -m pip uninstall -y -q pip && rm -f /usr/local/lib/python3.*/ensurepip/_bundled/*.whl
# pip itself leaves the running image: the server never installs anything, and pip carries its own old copies of
# urllib3, msgpack and setuptools, which trivy flagged
# (pip-audit runs from a venv of its own that is deleted: "pip uninstall pip-audit" left its dependencies, unpinned and
#  unchecked, in the running image)

COPY app app
COPY web web
COPY brand brand
COPY start.sh .

RUN useradd --system --uid 10001 --home /data kohai && mkdir -p /data && chown kohai /data && chmod 755 start.sh
USER kohai
# one allocator pool per thread kept memory at 450 MB after a 200-person load test; 2 pools: about 200 MB
ENV KOHAI_DATA=/data MALLOC_ARENA_MAX=2
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=4s --retries=3 \
  CMD python -c "import ssl,urllib.request,os;s='s' if os.path.exists('/data/tls/cert.pem') and os.environ.get('KOHAI_HTTPS')=='1' else '';urllib.request.urlopen(f'http{s}://127.0.0.1:8080/api/health',timeout=3,context=ssl._create_unverified_context())" || exit 1
CMD ["./start.sh"]
