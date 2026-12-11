"""One place that knows how a registry id maps to a lang key or an asset path.

Audit scripts used to re-derive these strings by hand and got them wrong three different ways
on 2026-12-11: `neoecoprototype:foo` became `item.foo` (namespace dropped), then
`item.neoecoprototype:foo` (colon left in), and bare names were compared against a registered-id
set that missed the integration/<mod>/ local DeferredRegisters. All three read as "missing"
when nothing was missing. Call these instead of concatenating.

Run `python tools/resource_ids.py` for a self test.
"""

DEFAULT_NAMESPACE = "neoecoprototype"


def split_id(value: str, default: str = DEFAULT_NAMESPACE) -> tuple[str, str]:
    """Return (namespace, path). A bare name gets `default`; a qualified id is left alone."""
    value = value.strip()
    if not value:
        raise ValueError("empty id")
    if ":" in value:
        namespace, path = value.split(":", 1)
        if not namespace or not path:
            raise ValueError(f"malformed id: {value!r}")
        return namespace, path
    return default, value


def full_id(value: str, default: str = DEFAULT_NAMESPACE) -> str:
    """Canonical `namespace:path`, safe as a map key or when comparing against recipe ids."""
    namespace, path = split_id(value, default)
    return f"{namespace}:{path}"


def lang_key(value: str, kind: str, default: str = DEFAULT_NAMESPACE) -> str:
    """MC translation key `kind.namespace.path`.

    Only the colon becomes a dot. A slash in the path stays a slash: that is what
    Item/Block.getDescriptionId() produces, since MC replaces only ':' with '.'.
    """
    namespace, path = split_id(value, default)
    return f"{kind}.{namespace}.{path}"


def asset_path(value: str, kind: str, ext: str, default: str = DEFAULT_NAMESPACE) -> str:
    """Path under `assets/`, e.g. `neoecoprototype/models/block/foo.json`."""
    namespace, path = split_id(value, default)
    return f"{namespace}/{kind}/{path}.{ext}"


def _self_test() -> None:
    cases = [
        (full_id("simplify_drive"), "neoecoprototype:simplify_drive"),
        (full_id("neoecoprototype:simplify_drive"), "neoecoprototype:simplify_drive"),
        (full_id("ae2:drive", "neoecoprototype"), "ae2:drive"),
        (lang_key("neoecoprototype:simplify_drive", "block"), "block.neoecoprototype.simplify_drive"),
        (lang_key("simplify_drive", "item"), "item.neoecoprototype.simplify_drive"),
        (lang_key("ae2:drive", "item"), "item.ae2.drive"),
        (asset_path("simplify_drive", "models/block", "json"), "neoecoprototype/models/block/simplify_drive.json"),
    ]
    for got, want in cases:
        if got != want:
            raise AssertionError(f"{got!r} != {want!r}")
    for bad in ("", "  ", "ns:", ":path"):
        try:
            split_id(bad)
        except ValueError:
            continue
        raise AssertionError(f"expected ValueError for {bad!r}")
    print(f"self test: {len(cases)} conversions + 4 malformed ids OK")


if __name__ == "__main__":
    _self_test()
