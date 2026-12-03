package sum

import "testing"

func TestSum(t *testing.T) {
	Sum(2, 3)
}

func TestSkipped(t *testing.T) {
	t.Skip()
	if Sum(1, 1) != 2 {
		t.Fatal("bad sum")
	}
}
