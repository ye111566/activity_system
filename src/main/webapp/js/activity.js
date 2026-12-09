(function () {
    var detailBox = document.getElementById('detail');
    var id = parseInt(new URLSearchParams(location.search).get('id'), 10);

    if (!id || id < 1) {
        detailBox.innerHTML = '<div class="empty">活动参数不对</div>';
        return;
    }

    function renderActions(a) {
        var box = document.getElementById('actions');
        var html = '';

        if (a.phase === 'signup') {
            if (a.myStatus === 'pending') {
                html += '<span class="badge open">申请审核中</span>';
                html += '<button id="cancelBtn" class="btn" type="button">退出申请</button>';
            } else if (a.myStatus === 'signed') {
                html += '<span class="badge open">已报名</span>';
                html += '<button id="cancelBtn" class="btn" type="button">退出活动</button>';
            } else if (a.myStatus === 'rejected') {
                html += '<span class="badge cancel">申请被拒绝</span>';
            } else if (a.signupCount >= a.capacity) {
                html += '<span class="badge full">名额已满</span>';
            } else {
                html += '<button id="signupBtn" class="btn primary" type="button">' +
                    (a.needApply ? '申请加入' : '立即报名') + '</button>';
            }
        } else if (a.phase === 'ongoing') {
            if (a.myStatus === 'signed') {
                if (a.myCheckinStatus === 'present') {
                    html += '<span class="badge open">已签到 ' + formatTime(a.myCheckinTime) + '</span>';
                } else if (a.checkinOpen) {
                    if (a.myCheckinStatus === 'absent') {
                        html += '<span class="badge cancel">缺勤</span>';
                    }
                    html += '<div class="checkin-box">' +
                        '<input id="codeInput" type="text" maxlength="4" inputmode="numeric" placeholder="4位签到口令">' +
                        '<button id="checkinBtn" class="btn primary" type="button">签到</button>' +
                        '</div>';
                } else if (a.myCheckinStatus === 'absent') {
                    html += '<span class="badge cancel">缺勤</span>';
                } else {
                    html += '<span class="badge">活动进行中 等待老师发布签到</span>';
                }
            } else {
                html += '<span class="badge">报名已经结束</span>';
            }
        } else {
            if (a.myCheckinStatus === 'present') {
                html += '<span class="badge open">已签到 ' + formatTime(a.myCheckinTime) + '</span>';
            } else if (a.myCheckinStatus === 'absent') {
                html += '<span class="badge cancel">缺勤</span>';
            } else {
                html += '<span class="badge">活动已结束</span>';
            }
        }
        box.innerHTML = html;
        bindActions();
    }

    function bindActions() {
        var signupBtn = document.getElementById('signupBtn');
        if (signupBtn) {
            signupBtn.addEventListener('click', async function () {
                signupBtn.disabled = true;
                var result = await apiPost('api/signups', { activityId: id });
                if (result.body.code === 'SUCCESS') {
                    toast(result.body.message);
                    load();
                } else {
                    toast(result.body.message || '操作失败', true);
                    signupBtn.disabled = false;
                }
            });
        }

        var cancelBtn = document.getElementById('cancelBtn');
        if (cancelBtn) {
            cancelBtn.addEventListener('click', async function () {
                if (!confirm('确定要退出这个活动吗')) {
                    return;
                }
                var result = await apiPost('api/signups', { activityId: id, action: 'cancel' });
                if (result.body.code === 'SUCCESS') {
                    toast('已退出活动');
                    load();
                } else {
                    toast(result.body.message || '取消失败', true);
                }
            });
        }

        var checkinBtn = document.getElementById('checkinBtn');
        if (checkinBtn) {
            checkinBtn.addEventListener('click', async function () {
                var code = document.getElementById('codeInput').value.trim();
                if (!/^\d{4}$/.test(code)) {
                    toast('签到口令是4位数字', true);
                    return;
                }
                checkinBtn.disabled = true;
                var result = await apiPost('api/checkin', { activityId: id, code: code });
                if (result.body.code === 'SUCCESS') {
                    toast('签到成功');
                    load();
                } else {
                    toast(result.body.message || '签到失败', true);
                    checkinBtn.disabled = false;
                }
            });
        }
    }

    function render(a) {
        var state = activityState(a);
        detailBox.innerHTML = '<article class="detail">' +
            '<h1>' + esc(a.title) + '</h1>' +
            '<div class="sub">' +
            '<span class="tag">' + esc(a.category) + '</span>' +
            '<span class="' + statusClass(phaseText(a.phase)) + '">' + phaseText(a.phase) + '</span>' +
            '<span class="' + statusClass(state) + '">' + esc(state) + '</span>' +
            '<span class="badge">负责老师 ' + esc(a.teacherName || '-') + '</span>' +
            '</div>' +
            '<dl class="info">' +
            '<dt>活动ID</dt><dd>' + a.id + '</dd>' +
            '<dt>活动时间</dt><dd>' + formatTime(a.startTime) + ' 到 ' + formatTime(a.endTime) + '</dd>' +
            '<dt>活动地点</dt><dd>' + esc(a.location) + '</dd>' +
            '<dt>活动阶段</dt><dd>' + phaseText(a.phase) + '</dd>' +
            '<dt>加入方式</dt><dd>' + (a.needApply ? '需要老师审核' : '直接报名') + '</dd>' +
            '<dt>报名人数</dt><dd>已报 ' + a.signupCount + ' 人 剩余 ' + a.remaining + ' 个名额</dd>' +
            (a.checkinOpen ? '<dt>签到截止</dt><dd>' + formatTime(a.activeSessionEnd) + '</dd>' : '') +
            (a.myCheckinTime ? '<dt>签到时间</dt><dd>' + formatTime(a.myCheckinTime) + '</dd>' : '') +
            '</dl>' +
            '<p class="desc-title">活动简介</p>' +
            '<p class="desc-text">' + esc(a.description || '暂无简介') + '</p>' +
            '<p class="desc-title">参与人（' + (a.participants ? a.participants.length : 0) + '）</p>' +
            '<div class="participants">' +
            (a.participants && a.participants.length
                ? a.participants.map(function (name) {
                    return '<span class="participant">' + esc(name) + '</span>';
                }).join('')
                : '<span class="tip-text">还没有人加入</span>') +
            '</div>' +
            '<div class="actions" id="actions"></div>' +
            '</article>';
        renderActions(a);
        focusCheckinFromAlert();
    }

    //从alert打开的签到标签页 自动滚到签到区并聚焦输入框
    function focusCheckinFromAlert() {
        if (new URLSearchParams(location.search).get('checkin') !== '1') {
            return;
        }
        var box = document.getElementById('actions');
        if (box) {
            box.scrollIntoView({ behavior: 'smooth', block: 'center' });
        }
        setTimeout(function () {
            var input = document.getElementById('codeInput');
            if (input) {
                input.focus();
            }
        }, 300);
    }

    async function load() {
        var result = await apiGet('api/activities?id=' + id);
        if (result.status === 401 || result.status === 403) {
            location.replace('index.html');
            return;
        }
        if (result.body.code !== 'SUCCESS') {
            detailBox.innerHTML = '<div class="empty">' + esc(result.body.message || '活动不存在') + '</div>';
            return;
        }
        render(result.body.data);
    }

    initPage('student').then(function (user) {
        if (user) {
            load();
        }
    });
})();
