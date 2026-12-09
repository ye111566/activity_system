(function () {
    var rows = document.getElementById('rows');

    function phaseOf(item) {
        var now = new Date();
        if (parseTime(item.startTime) > now) {
            return 'signup';
        }
        if (parseTime(item.endTime) > now) {
            return 'ongoing';
        }
        return 'ended';
    }

    function statusOf(item) {
        if (item.status === 'cancelled') {
            return '已取消报名';
        }
        if (item.status === 'rejected') {
            return '申请被拒绝';
        }
        if (item.status === 'pending') {
            return '申请审核中';
        }
        if (item.checkinStatus === 'present') {
            return '已签到';
        }
        if (item.checkinStatus === 'absent') {
            return '缺勤';
        }
        if (item.activeSessionId) {
            return '待签到';
        }
        if (phaseOf(item) === 'ended') {
            return '未签到';
        }
        return '已报名';
    }

    function row(item) {
        var state = statusOf(item);
        var phase = phaseOf(item);
        var actions = '<a class="btn small" href="activity.html?id=' + item.activityId + '">详情</a>';
        if (item.status === 'signed' && item.activeSessionId
            && item.checkinStatus !== 'present') {
            actions += ' <button class="btn small primary" data-act="checkin" data-id="'
                + item.activityId + '">签到</button>';
        }
        if (phase === 'signup' && (item.status === 'signed' || item.status === 'pending')) {
            actions += ' <button class="btn small danger" data-act="quit" data-id="'
                + item.activityId + '">退出</button>';
        }
        return '<tr>' +
            '<td>' + item.activityId + '</td>' +
            '<td class="wrap"><a href="activity.html?id=' + item.activityId + '">' +
            esc(item.activityTitle) + '</a></td>' +
            '<td>' + esc(item.category) + '</td>' +
            '<td>' + formatTime(item.startTime) + ' 到 ' + formatTime(item.endTime) + '</td>' +
            '<td>' + esc(item.location) + '</td>' +
            '<td>' + formatTime(item.signTime) + '</td>' +
            '<td><span class="' + statusClass(state) + '">' + esc(state) + '</span></td>' +
            '<td>' + formatTime(item.checkinTime) + '</td>' +
            '<td><div class="list-actions">' + actions + '</div></td>' +
            '</tr>';
    }

    async function load() {
        var result = await apiGet('api/signups');
        if (result.status === 401 || result.status === 403) {
            location.replace('index.html');
            return;
        }
        if (result.body.code !== 'SUCCESS') {
            rows.innerHTML = '<tr><td colspan="9">' + esc(result.body.message || '加载失败') + '</td></tr>';
            return;
        }
        var list = result.body.data || [];
        if (list.length === 0) {
            rows.innerHTML = '<tr><td colspan="9">还没有报名记录 <a href="activities.html">去看看活动</a></td></tr>';
            return;
        }
        rows.innerHTML = list.map(row).join('');
    }

    rows.addEventListener('click', async function (event) {
        var btn = event.target.closest('button[data-act]');
        if (!btn) {
            return;
        }
        var activityId = Number(btn.getAttribute('data-id'));
        if (btn.getAttribute('data-act') === 'quit') {
            if (!confirm('确定要退出这个活动吗')) {
                return;
            }
            btn.disabled = true;
            var quitResult = await apiPost('api/signups', { activityId: activityId, action: 'cancel' });
            btn.disabled = false;
            if (quitResult.body.code === 'SUCCESS') {
                toast('已退出活动');
                load();
            } else {
                toast(quitResult.body.message || '退出失败', true);
            }
            return;
        }

        var code = prompt('请输入老师公布的4位签到口令');
        if (code == null) {
            return;
        }
        if (!/^\d{4}$/.test(code.trim())) {
            alert('签到口令是4位数字');
            return;
        }
        btn.disabled = true;
        var result = await apiPost('api/checkin', { activityId: activityId, code: code.trim() });
        btn.disabled = false;
        if (result.body.code === 'SUCCESS') {
            toast('签到成功');
            load();
        } else {
            toast(result.body.message || '签到失败', true);
        }
    });

    initPage('student').then(function (user) {
        if (user) {
            load();
        }
    });
})();
