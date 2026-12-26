#!/usr/bin/env python3
"""Hook PreToolUse: impide que un agente use secretos en línea.

Un comando aprobado con "Don't ask again" se guarda completo en
.claude/settings.local.json. Si llevaba un token, el token queda en disco y puede
terminar en Git. Este hook corta el problema en el origen: el comando no se ejecuta.

Código de salida 2 = bloquear (stderr se le muestra al agente). Nunca imprime el valor.
"""
import json
import re
import sys

SECRET_PATTERNS = {
    "clave privada": r"-----BEGIN (?:[A-Z]+ )?PRIVATE KEY-----",
    "clave de AWS": r"\b(?:AKIA|ASIA)[0-9A-Z]{16}\b",
    "token de GitHub": r"\b(?:gh[pousr]_[A-Za-z0-9]{36,}|github_pat_[A-Za-z0-9_]{40,})\b",
    "clave de proveedor de IA": r"\bsk-[A-Za-z0-9_-]{20,}",
    "token de Slack": r"\bxox[abprs]-[A-Za-z0-9-]{10,}",
    "JWT": r"\beyJ[A-Za-z0-9_-]{10,}\.eyJ[A-Za-z0-9_-]{10,}\.[A-Za-z0-9_-]{10,}",
    "credencial en URL": r"\b[a-z][a-z0-9+.-]*://[^\s:/@$]+:[^\s@$/{<]{4,}@",
}
# Solo en comandos: VARIABLE_SECRETA=valor literal (se permiten $VAR, $(cmd) y <placeholder>).
INLINE_ASSIGNMENT = (
    r"(?i)\b[A-Z0-9_]*(?:PASSWORD|PASSWD|SECRET|TOKEN|API_?KEY|PRIVATE_KEY)\s*=\s*"
    r"[\"']?(?![\"']?[$<{])[^\s\"']{8,}"
)
FORBIDDEN_TARGETS = r"(?:^|/)(?:\.env(?:\.(?!example$)[^/]+)?|settings\.local\.json)$|(?:^|/)secrets/"


def find_problem(tool, tool_input):
    if tool == "Bash":
        text = tool_input.get("command", "")
        if re.search(INLINE_ASSIGNMENT, text):
            return "asignación de un secreto en línea"
    else:
        if re.search(FORBIDDEN_TARGETS, tool_input.get("file_path", "")):
            return "escritura en un archivo reservado para secretos"
        text = tool_input.get("content", "") + tool_input.get("new_string", "")
    for name, pattern in SECRET_PATTERNS.items():
        if re.search(pattern, text):
            return name
    return None


def main():
    try:
        event = json.load(sys.stdin)
    except ValueError:
        print("block_secrets: evento ilegible; se bloquea por seguridad.", file=sys.stderr)
        return 2
    problem = find_problem(event.get("tool_name", ""), event.get("tool_input", {}))
    if problem:
        print(
            f"Bloqueado: {problem}. Usa una variable ya exportada o un archivo de secrets/ "
            "(ver SECURITY.md).",
            file=sys.stderr,
        )
        return 2
    return 0


if __name__ == "__main__":
    sys.exit(main())
