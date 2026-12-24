package org.whiteant.throttleon.admin;

public enum AdminAction {
    /** 문제없음. 숨겨졌던 것도 다시 보인다. */
    DISMISS,
    /** 한줄평은 숨기고 벙은 취소한다. */
    TAKE_DOWN,
    /** 쓴 사람을 정지한다. 신고된 한줄평도 함께 숨긴다. */
    SUSPEND
}
