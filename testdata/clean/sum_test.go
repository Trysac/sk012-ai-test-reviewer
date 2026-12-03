package sum

import "testing"

func TestSum(t *testing.T) {
	if got := Sum(2, 3); got != 5 {
		t.Errorf("Sum(2, 3) = %d, want 5", got)
	}
}

func TestSumNegative(t *testing.T) {
	if testing.Short() {
		t.Skip("slow table, skipped in short mode")
	}
	assert.Equal(t, -1, Sum(2, -3))
}
