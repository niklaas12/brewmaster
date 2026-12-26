# Sucht ein JDK 21, wird von den anderen Skripten eingebunden. Eigener Pfad: JAVA_HOME_21 setzen
if [ -n "$JAVA_HOME_21" ]; then
    export JAVA_HOME=$JAVA_HOME_21
elif [ -d ~/scoop/apps/temurin21-jdk/current ]; then
    export JAVA_HOME=~/scoop/apps/temurin21-jdk/current
else
    for p in "/c/Program Files/Java"/jdk-21* "/c/Program Files/Eclipse Adoptium"/jdk-21*; do
        if [ -x "$p/bin/javac" ] || [ -x "$p/bin/javac.exe" ]; then
            export JAVA_HOME=$p
        fi
    done
fi
