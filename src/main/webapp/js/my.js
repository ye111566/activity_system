(function () {
    var rows = document.getElementById('rows');

    function statusOf(item) {
        if (item.status === 'cancelled') {
            return '已取消报名';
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
        if (parseTime(item.endTime) < new Date()) {
            return '未签到';
        }
        return '已报名';
    }

    function row(item) {
        var state = statusOf(item);
        var actions = '<a class="btn small" href="activity.html?id=' + item.activityId + '">详情</a>';
        if (item.status === 'signed' && item.activeSessionId
            && item.checkinStatus !== 'present') {
            actions += ' <button class="btn small primary" data-act="checkin" data-id="'
                + item.activityId + '">签到</button>';
        }
        return '<tr>' +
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
            rows.innerHTML = '<tr><td colspan="8">' + esc(result.body.message || '加载失败') + '</td></tr>';
            return;
        }
        var list = result.body.data || [];
        if (list.length === 0) {
            rows.innerHTML = '<tr><td colspan="8">还没有报名记录 <a href="activities.html">去看看活动</a></td></tr>';
            return;
        }
        rows.innerHTML = list.map(row).join('');
    }

    rows.addEventListener('click', async function (event) {
        var btn = event.target.closest('button[data-act="checkin"]');
        if (!btn) {
            return;
        }
        var activityId = Number(btn.getAttribute('data-id'));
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
