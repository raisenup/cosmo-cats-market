#!/usr/bin/env python3
"""Generate a local development RS256 JWT matching wiremock/__files/jwks.json."""

import argparse
import base64
import json
import pathlib
import subprocess
import time


def b64url(data: bytes) -> str:
    return base64.urlsafe_b64encode(data).rstrip(b"=").decode("ascii")


def ensure_dev_keypair(private_key: pathlib.Path, jwks_file: pathlib.Path) -> None:
    if private_key.exists():
        return
    private_key.parent.mkdir(parents=True, exist_ok=True)
    jwks_file.parent.mkdir(parents=True, exist_ok=True)
    subprocess.check_call(
        ["openssl", "genpkey", "-algorithm", "RSA", "-pkeyopt", "rsa_keygen_bits:2048", "-out", str(private_key)],
        stderr=subprocess.DEVNULL,
    )
    out = subprocess.check_output(
        ["openssl", "rsa", "-in", str(private_key), "-text", "-noout"],
        text=True,
    )
    mod_hex = []
    in_mod = False
    exp_int = 65537
    for line in out.splitlines():
        s = line.strip()
        if s.startswith("modulus:"):
            in_mod = True
            continue
        if in_mod:
            if s.startswith("publicExponent:"):
                in_mod = False
                exp_int = int(s.split()[1])
            else:
                mod_hex.append(s.replace(":", ""))
    mod_bytes = bytes.fromhex("".join(mod_hex)).lstrip(b"\x00")
    exp_bytes = exp_int.to_bytes((exp_int.bit_length() + 7) // 8, "big")
    jwks = {
        "keys": [
            {
                "kty": "RSA",
                "use": "sig",
                "alg": "RS256",
                "kid": "cosmo-cats-dev-key-1",
                "n": b64url(mod_bytes),
                "e": b64url(exp_bytes),
            }
        ]
    }
    jwks_file.write_text(json.dumps(jwks, indent=2) + "\n")


def main() -> None:
    parser = argparse.ArgumentParser(description="Mint a dev RS256 JWT for Cosmo Cats API")
    parser.add_argument("--sub", default="luna-cosmo-cat", help="Subject claim")
    parser.add_argument(
        "--roles",
        default="USER",
        help="Comma-separated roles (e.g. USER or USER,ADMIN)",
    )
    parser.add_argument("--ttl", type=int, default=3600, help="Token lifetime in seconds")
    args = parser.parse_args()

    repo_root = pathlib.Path(__file__).resolve().parent.parent
    private_key = repo_root / "wiremock" / "dev-private.pem"
    jwks_file = repo_root / "wiremock" / "__files" / "jwks.json"
    ensure_dev_keypair(private_key, jwks_file)

    now = int(time.time())
    header = {"alg": "RS256", "typ": "JWT", "kid": "cosmo-cats-dev-key-1"}
    payload = {
        "sub": args.sub,
        "iss": "http://localhost:8081",
        "iat": now,
        "exp": now + args.ttl,
        "roles": [r.strip() for r in args.roles.split(",") if r.strip()],
    }

    signing_input = (
        f"{b64url(json.dumps(header, separators=(',', ':')).encode())}."
        f"{b64url(json.dumps(payload, separators=(',', ':')).encode())}"
    )

    signature = subprocess.check_output(
        ["openssl", "dgst", "-sha256", "-sign", str(private_key)],
        input=signing_input.encode("ascii"),
    )

    print(f"{signing_input}.{b64url(signature)}")


if __name__ == "__main__":
    main()
