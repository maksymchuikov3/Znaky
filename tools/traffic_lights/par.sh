# par.sh <themes> <pixelRatio> group... : one browser per group
th=$1;pr=$2;shift 2;p=8770;for g in "$@";do node run.js $g $th $pr $p & p=$((p+1));done;wait
