#!/bin/sh
set -eu

SELF="$0"
while LINK="$(readlink "$SELF")"; do
	case "$LINK" in
		/*) SELF="$LINK";;
		*) SELF="${SELF%/*}/$LINK";;
	esac
done
BASEDIR="${SELF%/*}/.."

export PATH="$BASEDIR/libs:${PATH:-}"
export LD_LIBRARY_PATH="$BASEDIR/libs${LD_LIBRARY_PATH:+:$LD_LIBRARY_PATH}"
export DYLD_LIBRARY_PATH="$BASEDIR/libs${DYLD_LIBRARY_PATH:+:$DYLD_LIBRARY_PATH}"

TEST_CLASSES="$(cd "$BASEDIR/bin" && \
	find prog2/tests/pub -name '*Tests.class' \
	| sed 's#/#.#g; s#\.class$##' \
	| sort)"

if [ -z "$TEST_CLASSES" ]; then
	echo "No compiled public test classes found." >&2
	exit 1
fi

# shellcheck disable=SC2086
exec java -Djava.library.path="$BASEDIR/libs" \
	-cp "$BASEDIR/bin:$BASEDIR/libs/*" \
	org.junit.runner.JUnitCore $TEST_CLASSES
