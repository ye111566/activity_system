(function () {
    var detailBox = document.getElementById('detail');
    var id = parseInt(new URLSearchParams(location.search).get('id'), 10);

    if (!id || id < 1) {
        detailBox.innerHTML = '<div class="empty">活动参数不对</div>';
        return;
    }

    function renderActions(a) {
        var box = document.getElementById('actions');
        if (currentUser && currentUser.role === 'admin') {
            box.innerHTML = '<a class="btn" href="admin.html">到后台管理活动</a>';
            return;
        }
        if (a.status === 'cancelled') {
            box.innerHTML = '<span class="badge cancel">活动已取消</span>';
            return;
        }

        var html = '';
        if (a.myStatus === 'signed' && a.myCheckinTime) {
            html += '<span class="badge open">已签到 ' + formatTime(a.myCheckinTime) + '</span>';
        }
        if (a.myStatus === 'signed' && !a.myCheckinTime && a.checkinOpen) {
            html += '<div class="checkin-box">' +
                '<input id="codeInput" type="text" maxlength="10" placeholder="输入签到码">' +
                '<button id="checkinBtn" class="btn primary" type="button">签到</button>' +
                '</div>';
        }
        if (a.myStatus === 'signed' && !a.myCheckinTime && parseTime(a.startTime) > new Date()) {
            html += '<button id="cancelBtn" class="btn" type="button">取消报名</button>';
        }
        if (a.myStatus !== 'signed') {
            if (a.signupOpen) {
                html += '<button id="signupBtn" class="btn primary" type="button">立即报名</button>';
            } else {
                html += '<span class="' + statusClass(activityState(a)) + '">' +
                    esc(activityState(a)) + '</span>';
            }
        }
        box.innerHTML = html;
        bindActions(a);
    }

    function bindActions(a) {
        var signupBtn = document.getElementById('signupBtn');
        if (signupBtn) {
            signupBtn.addEventListener('click', async function () {
                signupBtn.disabled = true;
                var result = await apiPost('api/signups', { activityId: id });
                if (result.body.code === 'SUCCESS') {
                    toast('报名成功');
                    load();
                } else {
                    toast(result.body.message || '报名失败', true);
                    signupBtn.disabled = false;
                }
            });
        }

        var cancelBtn = document.getElementById('cancelBtn');
        if (cancelBtn) {
            cancelBtn.addEventListener('click', async function () {
                if (!confirm('确定要取消报名吗')) {
                    return;
                }
                var result = await apiPost('api/signups', { activityId: id, action: 'cancel' });
                if (result.body.code === 'SUCCESS') {
                    toast('已取消报名');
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
                if (!code) {
                    toast('请输入签到码', true);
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
            '<span class="' + statusClass(state) + '">' + esc(state) + '</span>' +
            (a.signupCount >= a.capacity ? '<span class="badge full">名额已满</span>' : '') +
            '</div>' +
            '<dl class="info">' +
            '<dt>活动时间</dt><dd>' + formatTime(a.startTime) + ' 到 ' + formatTime(a.endTime) + '</dd>' +
            '<dt>活动地点</dt><dd>' + esc(a.location) + '</dd>' +
            '<dt>报名时间</dt><dd>' + formatTime(a.signStart) + ' 到 ' + formatTime(a.signEnd) + '</dd>' +
            '<dt>报名人数</dt><dd>已报 ' + a.signupCount + ' 人 剩余 ' + a.remaining + ' 个名额</dd>' +
            (a.myCheckinTime ? '<dt>签到时间</dt><dd>' + formatTime(a.myCheckinTime) + '</dd>' : '') +
            '</dl>' +
            '<p class="desc-title">活动简介</p>' +
            '<p class="desc-text">' + esc(a.description || '暂无简介') + '</p>' +
            '<div class="actions" id="actions"></div>' +
            '</article>';
        renderActions(a);
    }

    async function load() {
        var result = await apiGet('api/activities?id=' + id);
        if (result.status === 401) {
            location.replace('index.html');
            return;
        }
        if (result.body.code !== 'SUCCESS') {
            detailBox.innerHTML = '<div class="empty">' + esc(result.body.message || '活动不存在') + '</div>';
            return;
        }
        render(result.body.data);
    }

    initPage().then(function (user) {
        if (user) {
            load();
        }
    });
})();
