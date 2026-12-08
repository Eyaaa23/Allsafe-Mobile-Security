"""Compare the login query and result handling at two checked-out revisions."""

import json
import re
import sys
from pathlib import Path

LOGIN = Path("app/src/main/java/infosecadventures/allsafe/challenges/SQLInjection.kt")


def inspect_login(root):
    text = (Path(root) / LOGIN).read_text(encoding="utf-8")
    start = text.index("login.setOnClickListener")
    end = text.index("return view", start)
    handler = text[start:end]
    return {
        "source": str(LOGIN),
        "query_line": text.count("\n", 0, text.index("db.rawQuery(", start)) + 1,
        "concatenates_username": "+ username.text.toString()" in handler,
        "binds_username_and_password": bool(re.search(
            r'db\.rawQuery\(\s*"SELECT 1 FROM user WHERE username = \? AND password = \? LIMIT 1",\s*'
            r"arrayOf\(username\.text\.toString\(\), md5\(password\.text\.toString\(\)\)\)",
            handler,
        )),
        "displays_password_column": "cursor.getString(2)" in handler and "Pass:" in handler,
    }


def main(before_root, after_root):
    before = inspect_login(before_root)
    after = inspect_login(after_root)
    expected_before = (True, False, True)
    expected_after = (False, True, False)
    keys = ("concatenates_username", "binds_username_and_password", "displays_password_column")
    passed = (
        tuple(before[key] for key in keys) == expected_before
        and tuple(after[key] for key in keys) == expected_after
    )
    print(json.dumps({"before": before, "after": after, "status": "pass" if passed else "fail"}, indent=2))
    return 0 if passed else 1


if __name__ == "__main__":
    sys.exit(main(*sys.argv[1:]))
