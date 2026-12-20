# WARP protocols: WireGuard, MASQUE and VANTIS

**Status:** research only. No protocol selector or runtime code is added by this document.  
**Date checked:** 2026-12-20.  
**Repository base:** `dev`.

## Executive findings

1. Cloudflare's consumer WARP apps moved to MASQUE as the default/preferred transport in December 2024. Cloudflare's announcement still described Auto, MASQUE and WireGuard as selectable choices on mobile, and its Linux documentation still documents manually selecting WireGuard. Therefore, a working official WARP app does **not** prove that WireGuard is available on the same network unless the official app is explicitly set to WireGuard.
2. sing-box has a native generic `masque-client` endpoint in the `v1.15.0-beta.3` source tag. This is not the same as proof that the current VANTIS AAR contains that version or that its generic MASQUE implementation is already compatible with Cloudflare's private WARP MASQUE handshake.
3. The third-party project `usque` implements Cloudflare WARP MASQUE in Go and is MIT-licensed. Its README lists Android arm64 binaries but explicitly says only Linux amd64 was tested; its native TUN mode is documented for Linux and Windows, not Android.
4. Recommendation: first finish the narrow WireGuard endpoint/handshake scan. If WireGuard still cannot handshake while the official client works, test the MASQUE client already present in sing-box before considering a second engine such as usque. Do not add a protocol toggle until one path has been tested end-to-end on the A31.

---

## 1. What does the sing-box v1.15.0-beta.3 source support?

### 1.1 WireGuard

The source tag defines a WireGuard endpoint and peer schema:

- [option/wireguard.go at v1.15.0-beta.3](https://github.com/SagerNet/sing-box/blob/v1.15.0-beta.3/option/wireguard.go)
- [transport/wireguard/endpoint.go at v1.15.0-beta.3](https://github.com/SagerNet/sing-box/blob/v1.15.0-beta.3/transport/wireguard/endpoint.go)
- [WireGuard endpoint documentation](https://sing-box.sagernet.org/configuration/endpoint/wireguard/)

The relevant fields are:

| Profile field | sing-box field | Meaning |
|---|---|---|
| Interface addresses | `endpoints[].address` | Local interface prefixes; not the peer server address. |
| Local private key | `endpoints[].private_key` | Base64 WireGuard private key. |
| Peer IP/host | `endpoints[].peers[].address` | Remote peer endpoint address. |
| Peer port | `endpoints[].peers[].port` | Remote UDP port. |
| Peer public key | `endpoints[].peers[].public_key` | Remote WireGuard public key. |
| Allowed routes | `endpoints[].peers[].allowed_ips` | Prefixes routed through the peer. |
| Keepalive | `persistent_keepalive_interval` | Seconds between keepalives. |
| Reserved bytes | `reserved` | Optional array of exactly three unsigned bytes. |

The source validates that a non-empty `reserved` array contains exactly three bytes and copies those bytes into the peer's reserved field in their existing order. It does not reverse or reorder them.

### 1.2 MASQUE client

**Yes: generic MASQUE client support exists in the sing-box v1.15.0-beta.3 source.** It is not limited to WireGuard.

Primary source files:

- [option/masque.go at v1.15.0-beta.3](https://github.com/SagerNet/sing-box/blob/v1.15.0-beta.3/option/masque.go)
- [protocol/masque/endpoint.go at v1.15.0-beta.3](https://github.com/SagerNet/sing-box/blob/v1.15.0-beta.3/protocol/masque/endpoint.go)
- [protocol/masque/client.go at v1.15.0-beta.3](https://github.com/SagerNet/sing-box/blob/v1.15.0-beta.3/protocol/masque/client.go)
- [MASQUE client documentation](https://sing-box.sagernet.org/configuration/endpoint/masque-client/)
- [sing-box changelog: MASQUE support introduced in 1.15.0-alpha.7](https://sing-box.sagernet.org/changelog/)

The endpoint options include:

- `server` and `server_port`;
- `protocol`, `path` and custom `headers`;
- HTTP version selection; version 3 is the default when version is omitted;
- TLS configuration;
- optional username/password;
- static local tunnel addresses and advertised routes;
- MTU and QUIC options.

The same source tag's outbound TLS options include `client_certificate` and `client_key`, in addition to SNI/server-name and normal TLS settings:

- [option/tls.go at v1.15.0-beta.3](https://github.com/SagerNet/sing-box/blob/v1.15.0-beta.3/option/tls.go)

This proves that the sing-box source contains a configurable HTTP/3-capable MASQUE client and configurable TLS client-certificate fields. It does **not** prove that the generic client can complete Cloudflare WARP's specific enrollment, certificate, HTTP/3 and packet-flow requirements without additional adaptation.

### 1.3 Is the AAR in VANTIS definitely v1.15.0-beta.3?

**تأیید نشد.**

The current VANTIS Gradle file references local binaries:

- `app/libs/libbox.aar`
- `app/libs/libbox-legacy.aar`

Those AAR files are not present in the checked Git tree. The version string `v1.15.0-beta.3` is therefore a reported target, not a version independently extracted from the actual AAR binary. The source-tag findings above are valid for that upstream tag only. Exact binary parity with the AAR used on the A31 remains **تأیید نشد** until the actual AAR metadata or symbols are inspected.

---

## 2. Cloudflare's MASQUE implementation and usque

### 2.1 What usque is

[usque](https://github.com/Diniboy1123/usque) is an unofficial open-source Cloudflare WARP client that uses MASQUE.

- Language: Go. Its [go.mod](https://github.com/Diniboy1123/usque/blob/main/go.mod) declares Go 1.27.5 and dependencies including quic-go and a Connect-IP implementation.
- License: [MIT](https://github.com/Diniboy1123/usque/blob/main/LICENSE.md).
- Features: registration/enrollment, MASQUE tunnel, SOCKS5 and HTTP proxy modes, and a native TUN mode.
- Android: its [README](https://github.com/Diniboy1123/usque/blob/main/README.md) lists Android arm64 release binaries, but explicitly warns that only the Linux amd64 binary was tested.
- Native TUN: the README documents native TUN mode for Linux and Windows only. Android VpnService integration is therefore not a ready-made, verified feature.

Its protocol research is useful but is reverse engineering, not a Cloudflare protocol specification:

- [usque RESEARCH.md](https://github.com/Diniboy1123/usque/blob/main/RESEARCH.md)
- [usque README](https://github.com/Diniboy1123/usque/blob/main/README.md)

The research describes Cloudflare's MASQUE request using HTTP/3 CONNECT with the non-standard protocol token `cf-connect-ip`, authority `cloudflareaccess.com`, path `/`, and SNI `consumer-masque.cloudflareclient.com`. It also describes a P-256/secp256r1 device key and client-certificate-based TLS authentication. These are observations from reverse engineering and must not be treated as a stable public Cloudflare contract.

### 2.2 What would integrating usque into VANTIS require?

There are three broad options:

**A. Run usque as a second engine/process**

- Package and launch a Go executable per Android ABI, or build a native library/JNI bridge.
- Connect its packet interface to Android's existing `VpnService` TUN file descriptor.
- Coordinate lifecycle, foreground-service state, routing, DNS, network changes, stop/restart and error reporting with the existing sing-box service.
- Prevent two components from trying to own the same TUN interface.

The published native TUN implementation is documented for Linux/Windows, not Android. A direct Android VpnService adapter would need development and testing. **Ready-to-use Android integration: تأیید نشد.**

**B. Run usque as a local SOCKS/HTTP proxy behind sing-box**

- usque owns the Cloudflare MASQUE connection and exposes a loopback proxy.
- sing-box remains responsible for the single Android VpnService/TUN and forwards selected traffic to that proxy.
- This creates a two-layer routing stack and requires careful handling of UDP, DNS, proxy loops, app restarts and failure states. Whether all required traffic types work through the chosen usque proxy mode must be tested.

**C. Replace sing-box only for WARP mode**

- A dedicated usque-derived packet engine would replace the sing-box WireGuard endpoint for WARP.
- The app would still need a stable Android VpnService-to-engine packet adapter, lifecycle coordination and secure credential storage.
- This avoids running two packet engines at once, but creates a second networking implementation to maintain.

### 2.3 Why a second engine is not the first choice

A second engine adds:

- another native dependency and supply-chain surface;
- additional Go/QUIC/gVisor code and ABI packaging;
- more lifecycle and crash cases;
- risk of competing TUN ownership or routing loops;
- more code to audit for credential handling, DNS leaks and logging;
- additional long-term maintenance.

There is no reason to accept those costs before checking the MASQUE client already present in the reported sing-box version.

---

## 3. Did Cloudflare migrate WARP to MASQUE, and could that explain the WireGuard failure?

### 3.1 Confirmed Cloudflare changes

Cloudflare announced on **2024-12-27** that consumer 1.1.1.1/WARP applications and Zero Trust agents were moving to MASQUE as the default/preferred transport. The announcement described Auto, MASQUE and WireGuard choices on mobile and documented CLI commands to select WireGuard or MASQUE on desktop:

- [Cloudflare announcement: MASQUE now powers 1.1.1.1 and WARP apps](https://blog.cloudflare.com/masque-now-powers-1-1-1-1-and-warp-apps/)

Cloudflare's current consumer Linux documentation still shows both choices and lists MASQUE as the default:

- [Cloudflare WARP for Linux: switch tunnel protocol](https://developers.cloudflare.com/warp-client/get-started/linux/)

The current WARP modes documentation describes consumer Traffic and DNS mode as using MASQUE:

- [Cloudflare WARP modes](https://developers.cloudflare.com/warp-client/warp-modes/)

### 3.2 What this does and does not prove

If the official WARP app on the user's network is currently connected using its default MASQUE mode, then its success does **not** establish that WireGuard UDP is allowed on that network. MASQUE uses HTTP/3 over QUIC and can traverse networks that treat WireGuard UDP differently.

However, Cloudflare has not publicly stated in these sources that WireGuard has been removed. Its Linux documentation still provides an explicit WireGuard selection command, and its 2024 announcement listed WireGuard as a selectable mobile option.

Therefore:

- “The official WARP app connects, so WireGuard must work”: **incorrect** unless the official app is confirmed to be using WireGuard.
- “Cloudflare migrated to MASQUE, so all WireGuard endpoints are disabled”: **تأیید نشد**.
- “The current VANTIS handshake failure is caused by Iranian filtering”: **تأیید نشد**. The failure could still involve endpoint reachability, port policy, account/profile values or packet metadata.
- If the official app is manually switched to WireGuard and still connects on the same network, that would weaken the network-blocking hypothesis and shift attention back to VANTIS's registration/profile implementation.

### 3.3 Cloudflare firewall ranges and the proposed scan ranges

Cloudflare's official Cloudflare One firewall documentation currently lists:

| Protocol / context | Officially documented IPv4 range | UDP ports |
|---|---|---|
| Cloudflare One WireGuard | `162.159.193.0/24` | 2408 default; 500, 1701, 4500 fallback |
| Cloudflare One MASQUE | `162.159.197.0/24` | 443 default; 500, 1701, 4500, 4443, 8443, 8095 fallback |
| Consumer WARP pre-login | `162.159.192.0/24` | The cited firewall page identifies the range but does not explicitly establish that every Cloudflare One port applies to consumer WARP. |

Source: [Cloudflare One Client firewall requirements](https://developers.cloudflare.com/cloudflare-one/team-and-resources/devices/cloudflare-one-client/deployment/firewall/).

The following proposed ranges do not appear as consumer WireGuard ingress ranges in the cited official documentation:

- `162.159.195.0/24`: **تأیید نشد**.
- `188.114.96.0/24` through `188.114.99.0/24`: **تأیید نشد** as WARP WireGuard ingress ranges. Cloudflare IP ownership alone would not prove that these ranges accept WARP WireGuard handshakes.

The endpoint scanner therefore treats these as experimental candidates, not as official Cloudflare endpoint lists. A negative result from one sample address per range does not prove that the whole /24 is unavailable.

---

## 4. VANTIS WireGuard profile audit

The source-tag schema and implementation show the following:

| Field | VANTIS profile generation | Upstream sing-box v1.15.0-beta.3 | Audit |
|---|---|---|---|
| Endpoint type | `type: wireguard` | WireGuard endpoint | Matches schema. |
| Peer address | Numeric IP after PR #43 | `peers[].address` string | Correct field. |
| Peer port | `peers[].port` | uint16 | Correct field/range. |
| Local addresses | API `config.interface.addresses.v4/v6`, normalized to CIDR | `endpoints[].address` list of prefixes | Correct location and expected prefix form. Actual account values are private and must be masked in reports. |
| MTU | 1280 | `mtu` uint32 | Valid. The sing-box default is different, but explicit 1280 is accepted by the schema. |
| Allowed IPs | `0.0.0.0/0`, `::/0` | `peers[].allowed_ips` list of prefixes | Correct for full-tunnel routing. |
| Keepalive | 25 seconds | `persistent_keepalive_interval` uint16 | Valid. |
| Reserved | Base64-decode `client_id`, require three bytes, convert each byte to unsigned integer in existing order | Exactly three `uint8` values; upstream copies the slice in order | Shape and byte order match the upstream implementation. |

### 4.1 Reserved byte order

VANTIS currently obtains the three reserved values by Base64-decoding the API's `client_id` and preserving the decoded byte order. It does not reverse the array or convert it to a big-endian integer.

The sing-box source validates three bytes and copies them sequentially into the peer's three-byte reserved field:

- [sing-box WireGuard endpoint source](https://github.com/SagerNet/sing-box/blob/v1.15.0-beta.3/transport/wireguard/endpoint.go)
- [sing-box WireGuard options](https://github.com/SagerNet/sing-box/blob/v1.15.0-beta.3/option/wireguard.go)

A public wgcf issue gives an illustrative example: Base64 `qBoV` decodes to `[168, 26, 21]`. That is community evidence, not a Cloudflare specification:

- [wgcf issue #483](https://github.com/ViRb3/wgcf/issues/483)

**Conclusion:** the current VANTIS conversion logic preserves the expected three-byte order. A wrong reserved value for the user's specific account is not proven by the current log alone; the actual account's decoded values must remain private and should only be checked locally.

### 4.2 Masked profile shape

The profile shape generated by VANTIS is:

```jsonc
{
  "log": { "level": "debug" },
  "dns": {
    "servers": [
      { "tag": "warp-dns-v4", "type": "udp", "server": "1.1.1.1", "detour": "warp-wg" },
      { "tag": "warp-dns-v4-secondary", "type": "udp", "server": "1.0.0.1", "detour": "warp-wg" }
    ],
    "final": "warp-dns-v4"
  },
  "endpoints": [{
    "type": "wireguard",
    "tag": "warp-wg",
    "system": false,
    "mtu": 1280,
    "address": ["<MASKED_LOCAL_IPV4_CIDR>", "<MASKED_LOCAL_IPV6_CIDR>"],
    "private_key": "<MASKED_PRIVATE_KEY>",
    "peers": [{
      "address": "<NUMERIC_PEER_IP>",
      "port": 2408,
      "public_key": "<MASKED_PEER_PUBLIC_KEY>",
      "allowed_ips": ["0.0.0.0/0", "::/0"],
      "persistent_keepalive_interval": 25,
      "reserved": [0, 0, 0] // placeholder only; replace with the three decoded client_id bytes in original order
    }]
  }],
  "route": { "final": "warp-wg" }
}
```

The exact local addresses, private key, peer public key and three reserved bytes are account-specific. They are deliberately not copied into this document. The `[0, 0, 0]` reserved array above is a structural placeholder only, not a recommendation to overwrite the account-specific values. The actual AAR parser acceptance and live handshake remain **تأیید نشد** until device testing.

---

## 5. Recommendation for VANTIS

### First: complete the limited WireGuard scan

This is the smallest experiment because it keeps the existing engine and TUN architecture. It tests whether a real WireGuard handshake response arrives for the account's existing peer identity across a small candidate list. It is not a full port scan of every host in the listed subnets.

If one candidate returns a handshake response, save that endpoint and continue with WireGuard. If none does, that is evidence against the tested candidates, not proof that all Cloudflare WireGuard endpoints are blocked.

### Second: test sing-box's built-in MASQUE endpoint before adding usque

The upstream sing-box tag already has a MASQUE client endpoint and configurable HTTP/3/TLS client-certificate fields. If the actual VANTIS AAR is confirmed to contain this support, the next experiment should be a separate, isolated WARP MASQUE profile using Cloudflare's required protocol parameters and a separately enrolled P-256 client identity.

This approach can preserve the current single `VpnService` and sing-box lifecycle. It still requires careful implementation of the undocumented Cloudflare registration/enrollment flow and end-to-end testing. Compatibility is **تأیید نشد**.

### Avoid adding usque as a second engine for now

usque is a useful reference implementation, but directly embedding it would increase binary size, dependencies, Android TUN integration work and maintenance burden. The current sing-box source already has generic MASQUE support, so a second engine is not justified before testing that built-in path.

**Decision recommendation:** keep the app WireGuard-only for the current scanner test. Do not add a protocol selector or a second engine now. After the scan and AAR-version check, decide whether to prototype MASQUE inside the existing sing-box engine. No protocol option is added by this document.

---

## Sources

- [Cloudflare: MASQUE now powers 1.1.1.1 and WARP apps (2024-12-27)](https://blog.cloudflare.com/masque-now-powers-1-1-1-1-and-warp-apps/)
- [Cloudflare consumer WARP Linux protocol selection](https://developers.cloudflare.com/warp-client/get-started/linux/)
- [Cloudflare WARP modes](https://developers.cloudflare.com/warp-client/warp-modes/)
- [Cloudflare One firewall requirements and ingress ranges](https://developers.cloudflare.com/cloudflare-one/team-and-resources/devices/cloudflare-one-client/deployment/firewall/)
- [sing-box v1.15.0-beta.3 MASQUE options](https://github.com/SagerNet/sing-box/blob/v1.15.0-beta.3/option/masque.go)
- [sing-box v1.15.0-beta.3 MASQUE client implementation](https://github.com/SagerNet/sing-box/blob/v1.15.0-beta.3/protocol/masque/client.go)
- [sing-box v1.15.0-beta.3 MASQUE endpoint registration](https://github.com/SagerNet/sing-box/blob/v1.15.0-beta.3/protocol/masque/endpoint.go)
- [sing-box v1.15.0-beta.3 TLS options](https://github.com/SagerNet/sing-box/blob/v1.15.0-beta.3/option/tls.go)
- [sing-box v1.15.0-beta.3 WireGuard options](https://github.com/SagerNet/sing-box/blob/v1.15.0-beta.3/option/wireguard.go)
- [sing-box v1.15.0-beta.3 WireGuard implementation](https://github.com/SagerNet/sing-box/blob/v1.15.0-beta.3/transport/wireguard/endpoint.go)
- [usque README](https://github.com/Diniboy1123/usque/blob/main/README.md)
- [usque reverse-engineering research](https://github.com/Diniboy1123/usque/blob/main/RESEARCH.md)
- [usque MIT license](https://github.com/Diniboy1123/usque/blob/main/LICENSE.md)
- [usque Go module dependencies](https://github.com/Diniboy1123/usque/blob/main/go.mod)
- [wgcf reserved-byte example issue](https://github.com/ViRb3/wgcf/issues/483)
- [RFC 9484: Proxying IP in HTTP](https://datatracker.ietf.org/doc/html/rfc9484)
