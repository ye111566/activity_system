(function () {
    var form = document.getElementById('activityForm');
    var formPanel = document.getElementById('formPanel');
    var formTitle = document.getElementById('formTitle');
    var submitBtn = document.getElementById('submitBtn');
    var cancelEditBtn = document.getElementById('cancelEditBtn');
    var fTitle = document.getElementById('fTitle');
    var fCategory = document.getElementById('fCategory');
    var fLocation = document.getElementById('fLocation');
    var fCapacity = document.getElementById('fCapacity');
    var fNeedApply = document.getElementById('fNeedApply');
    var fStart = document.getElementById('fStart');
    var fEnd = document.getElementById('fEnd');
    var fDesc = document.getElementById('fDesc');

    var activityRows = document.getElementById('activityRows');

    var attendeePanel = document.getElementById('attendeePanel');
    var attendeeTitle = document.getElementById('attendeeTitle');
    var attendeeRows = document.getElementById('attendeeRows');
    var addStudentBox = document.getElementById('addStudentBox');
    var addStudentSelect = document.getElementById('addStudentSelect');
    var addStudentBtn = document.getElementById('addStudentBtn');
    var listLockedTip = document.getElementById('listLockedTip');

    var attendancePanel = document.getElementById('attendancePanel');
    var attendanceTitle = document.getElementById('attendanceTitle');
    var attendanceSession = document.getElementById('attendanceSession');
    var attendanceRows = document.getElementById('attendanceRows');

    var checkinPanel = document.getElementById('checkinPanel');
    var checkinTitle = document.getElementById('checkinTitle');
    var codeMode = document.getElementById('codeMode');
    var fixedCodeField = document.getElementById('fixedCodeField');
    var fixedCode = document.getElementById('fixedCode');
    var minutes = document.getElementById('minutes');
    var publishBtn = document.getElementById('publishBtn');

    var activities = [];
    var editingId = 0;
    var attendeeActivityId = 0;
    var attendanceActivityId = 0;
    var checkinActivity = null;

    function signupStatusText(s) {
        if (s.status === 'pending') {
            return '申请中';
        }
        if (s.status === 'signed') {
            return '已报名';
        }
        if (s.status === 'rejected') {
            return '已拒绝';
        }
        return '已取消';
    }

    function findActivity(id) {
        return activities.filter(function (a) {
            return a.id === id;
        })[0];
    }

    function renderActivities() {
        if (activities.length === 0) {
            activityRows.innerHTML = '<tr><td colspan="8">还没有发布过活动</td></tr>';
            return;
        }
        activityRows.innerHTML = activities.map(function (a) {
            var buttons = '<button class="btn small" data-act="attendees" data-id="' + a.id + '">名单</button>';
            if (a.phase === 'signup') {
                buttons += '<button class="btn small" data-act="edit" data-id="' + a.id + '">编辑</button>';
                buttons += '<button class="btn small danger" data-act="delete" data-id="' + a.id + '">删除</button>';
            } else if (a.activeSessionId) {
                buttons += '<button class="btn small" data-act="attendance" data-id="' + a.id + '">查看签到</button>';
            } else if (a.phase === 'ongoing') {
                buttons += '<button class="btn small primary" data-act="publish" data-id="' + a.id + '">发布签到</button>';
                if (a.latestSessionId) {
                    buttons += '<button class="btn small" data-act="attendance" data-id="' + a.id + '">查看签到</button>';
                }
            } else if (a.latestSessionId) {
                buttons += '<button class="btn small" data-act="attendance" data-id="' + a.id + '">查看签到</button>';
            }

            var session;
            if (a.latestSessionId) {
                session = '<span class="code-text">口令 ' + esc(a.signCode) + '</span>' +
                    (a.latestSessionActive
                        ? '<div><span class="badge open">进行中</span></div>'
                        : '<div><span class="badge">已结束</span></div>');
            } else {
                session = '<span class="badge">未发布</span>';
            }

            return '<tr>' +
                '<td>' + a.id + '</td>' +
                '<td class="wrap">' + esc(a.title) + '</td>' +
                '<td><span class="' + statusClass(phaseText(a.phase)) + '">' +
                phaseText(a.phase) + '</span></td>' +
                '<td>' + formatTime(a.startTime) + ' 到 ' + formatTime(a.endTime) + '</td>' +
                '<td>' + a.signupCount + ' / ' + a.presentCount + '</td>' +
                '<td>' + (a.needApply ? '需要审核' : '直接加入') + '</td>' +
                '<td>' + session + '</td>' +
                '<td><div class="list-actions">' + buttons + '</div></td>' +
                '</tr>';
        }).join('');
    }

    async function loadActivities() {
        var result = await apiGet('api/teacher/activities');
        if (result.status === 401 || result.status === 403) {
            location.replace('index.html');
            return;
        }
        if (result.body.code !== 'SUCCESS') {
            toast(result.body.message || '加载活动失败', true);
            return;
        }
        activities = result.body.data || [];
        renderActivities();
    }

    function fillForm(a) {
        editingId = a.id;
        formPanel.hidden = false;
        fTitle.value = a.title;
        fCategory.value = a.category;
        fLocation.value = a.location;
        fCapacity.value = a.capacity;
        fNeedApply.value = a.needApply ? '1' : '0';
        fStart.value = toInputTime(a.startTime);
        fEnd.value = toInputTime(a.endTime);
        fDesc.value = a.description;
        formTitle.textContent = '修改活动';
        submitBtn.textContent = '保存修改';
        cancelEditBtn.hidden = false;
        formPanel.scrollIntoView({ behavior: 'smooth' });
    }

    function resetForm() {
        editingId = 0;
        form.reset();
        fCapacity.value = 50;
        fNeedApply.value = '0';
        formTitle.textContent = '发布活动';
        submitBtn.textContent = '发布活动';
        cancelEditBtn.hidden = true;
        formPanel.hidden = true;
    }

    function openCreateForm() {
        resetForm();
        formPanel.hidden = false;
        formTitle.textContent = '发布活动';
        submitBtn.textContent = '发布活动';
        formPanel.scrollIntoView({ behavior: 'smooth' });
        fTitle.focus();
    }

    async function openAttendees(a) {
        attendeeActivityId = a.id;
        attendeePanel.hidden = false;
        attendeeTitle.textContent = a.title + ' 的名单';
        var editable = a.phase === 'signup';
        addStudentBox.hidden = !editable;
        listLockedTip.hidden = editable;
        await loadAttendees();
        if (editable) {
            await loadAddableStudents();
        }
        attendeePanel.scrollIntoView({ behavior: 'smooth' });
    }

    async function loadAttendees() {
        var result = await apiGet('api/teacher/signups?activityId=' + attendeeActivityId);
        if (result.body.code !== 'SUCCESS') {
            attendeeRows.innerHTML = '<tr><td colspan="5">' + esc(result.body.message || '加载失败') + '</td></tr>';
            return;
        }
        renderAttendees(result.body.data || []);
    }

    function renderAttendees(list) {
        if (list.length === 0) {
            attendeeRows.innerHTML = '<tr><td colspan="5">还没有人报名</td></tr>';
            return;
        }
        attendeeRows.innerHTML = list.map(function (s) {
            var status = signupStatusText(s);
            var action = '';
            if (s.status === 'pending') {
                action = '<button class="btn small primary" data-act="approve" data-user="' + esc(s.userId) + '">通过</button>' +
                    '<button class="btn small danger" data-act="reject" data-user="' + esc(s.userId) + '">拒绝</button>';
            } else if (s.status === 'signed') {
                action = '<button class="btn small danger" data-act="remove" data-user="' + esc(s.userId) + '">移出名单</button>';
            }
            return '<tr>' +
                '<td>' + esc(s.realName) + '</td>' +
                '<td>' + esc(s.userId) + '</td>' +
                '<td>' + formatTime(s.signTime) + '</td>' +
                '<td><span class="' + statusClass(status === '申请中' ? '申请中' : status) + '">' + status + '</span></td>' +
                '<td><div class="list-actions">' + action + '</div></td>' +
                '</tr>';
        }).join('');
    }

    async function loadAddableStudents() {
        var result = await apiGet('api/teacher/students?activityId=' + attendeeActivityId);
        addStudentSelect.innerHTML = '';
        if (result.body.code !== 'SUCCESS') {
            return;
        }
        var list = result.body.data || [];
        if (list.length === 0) {
            addStudentSelect.innerHTML = '<option value="">没有可以加入的学生</option>';
            return;
        }
        addStudentSelect.innerHTML = list.map(function (u) {
            return '<option value="' + esc(u.userId) + '">' + esc(u.realName) + '（' + esc(u.userId) + '）</option>';
        }).join('');
    }

    function openAttendance(a) {
        attendanceActivityId = a.id;
        attendancePanel.hidden = false;
        attendanceTitle.textContent = a.title + ' 的签到';
        attendanceSession.innerHTML =
            '<p>签到口令 <b>' + esc(a.signCode) + '</b> ' +
            (a.latestSessionActive ? '<span class="badge open">进行中</span>' : '<span class="badge">已结束</span>') + '</p>' +
            '<p>签到时间 ' + formatTime(a.latestSessionStart) + ' 到 ' + formatTime(a.latestSessionEnd) + '</p>';
        loadAttendance();
        attendancePanel.scrollIntoView({ behavior: 'smooth' });
    }

    async function loadAttendance() {
        var result = await apiGet('api/teacher/signups?activityId=' + attendanceActivityId);
        if (result.body.code !== 'SUCCESS') {
            attendanceRows.innerHTML = '<tr><td colspan="6">' + esc(result.body.message || '加载失败') + '</td></tr>';
            return;
        }
        renderAttendance(result.body.data || []);
    }

    function renderAttendance(list) {
        var signed = list.filter(function (s) {
            return s.status === 'signed';
        });
        if (signed.length === 0) {
            attendanceRows.innerHTML = '<tr><td colspan="6">还没有报名通过的学生</td></tr>';
            return;
        }
        attendanceRows.innerHTML = signed.map(function (s) {
            var checkin = checkinText(s);
            var type = s.checkinType === 'code' ? '口令签到'
                : (s.checkinType === 'teacher' ? '老师修改'
                    : (s.checkinType === 'system' ? '系统标记'
                        : (s.checkinType === 'admin' ? '管理员修改' : '-')));
            return '<tr>' +
                '<td>' + esc(s.realName) + '</td>' +
                '<td>' + esc(s.userId) + '</td>' +
                '<td><span class="' + statusClass(checkin) + '">' + checkin + '</span></td>' +
                '<td>' + formatTime(s.checkinTime) + '</td>' +
                '<td>' + type + '</td>' +
                '<td><div class="list-actions">' +
                '<button class="btn small" data-act="present" data-user="' + esc(s.userId) + '">设为签到</button>' +
                '<button class="btn small danger" data-act="absent" data-user="' + esc(s.userId) + '">设为缺勤</button>' +
                '</div></td>' +
                '</tr>';
        }).join('');
    }

    async function reloadAfterAttendeeChange() {
        await loadAttendees();
        await loadActivities();
        await loadAddableStudents();
    }

    activityRows.addEventListener('click', function (event) {
        var btn = event.target.closest('button[data-act]');
        if (!btn) {
            return;
        }
        var id = Number(btn.getAttribute('data-id'));
        var a = findActivity(id);
        if (!a) {
            return;
        }
        var act = btn.getAttribute('data-act');
        if (act === 'edit') {
            fillForm(a);
        } else if (act === 'delete') {
            deleteActivity(a);
        } else if (act === 'attendees') {
            openAttendees(a);
        } else if (act === 'attendance') {
            openAttendance(a);
        } else if (act === 'publish') {
            openCheckin(a);
        }
    });

    async function deleteActivity(a) {
        if (!confirm('删除以后活动 报名记录 签到记录都会没有 确定删除「' + a.title + '」吗')) {
            return;
        }
        var result = await apiPost('api/teacher/activities', { action: 'delete', id: a.id });
        if (result.body.code === 'SUCCESS') {
            toast('活动已删除');
            loadActivities();
        } else {
            toast(result.body.message || '删除失败', true);
        }
    }

    form.addEventListener('submit', async function (event) {
        event.preventDefault();
        var data = {
            action: 'save',
            id: editingId,
            title: fTitle.value.trim(),
            category: fCategory.value,
            location: fLocation.value.trim(),
            capacity: fCapacity.value,
            needApply: fNeedApply.value,
            description: fDesc.value.trim(),
            startTime: fStart.value,
            endTime: fEnd.value
        };
        if (!data.title || !data.location || !data.startTime || !data.endTime) {
            toast('请把活动名称 地点和时间填完', true);
            return;
        }
        submitBtn.disabled = true;
        var result = await apiPost('api/teacher/activities', data);
        submitBtn.disabled = false;
        if (result.body.code === 'SUCCESS') {
            toast(result.body.message);
            resetForm();
            loadActivities();
        } else {
            toast(result.body.message || '保存失败', true);
        }
    });

    function openCheckin(a) {
        checkinActivity = a;
        checkinPanel.hidden = false;
        checkinTitle.textContent = a.title + ' 的签到';
        codeMode.value = 'random';
        fixedCode.value = '';
        fixedCodeField.hidden = true;
        minutes.value = 30;
        checkinPanel.scrollIntoView({ behavior: 'smooth' });
    }

    codeMode.addEventListener('change', function () {
        fixedCodeField.hidden = codeMode.value !== 'fixed';
    });

    document.getElementById('checkinForm').addEventListener('submit', async function (event) {
        event.preventDefault();
        if (!checkinActivity) {
            return;
        }
        var code = fixedCode.value.trim();
        if (codeMode.value === 'fixed' && !/^\d{4}$/.test(code)) {
            toast('固定口令要填4位数字', true);
            return;
        }
        publishBtn.disabled = true;
        var result = await apiPost('api/teacher/checkin', {
            activityId: checkinActivity.id,
            mode: codeMode.value,
            code: code,
            minutes: minutes.value
        });
        publishBtn.disabled = false;
        if (result.body.code === 'SUCCESS') {
            toast('签到已发布 口令 ' + result.body.data.code);
            checkinPanel.hidden = true;
            loadActivities();
        } else {
            toast(result.body.message || '发布失败', true);
        }
    });

    addStudentBtn.addEventListener('click', async function () {
        var userId = addStudentSelect.value;
        if (!userId) {
            return;
        }
        addStudentBtn.disabled = true;
        var result = await apiPost('api/teacher/signups', {
            action: 'add',
            activityId: attendeeActivityId,
            userId: userId
        });
        addStudentBtn.disabled = false;
        if (result.body.code === 'SUCCESS') {
            toast('已加入名单');
            reloadAfterAttendeeChange();
        } else {
            toast(result.body.message || '加入失败', true);
        }
    });

    attendeeRows.addEventListener('click', async function (event) {
        var btn = event.target.closest('button[data-act]');
        if (!btn) {
            return;
        }
        btn.disabled = true;
        var result = await apiPost('api/teacher/signups', {
            action: btn.getAttribute('data-act'),
            activityId: attendeeActivityId,
            userId: btn.getAttribute('data-user')
        });
        if (result.body.code === 'SUCCESS') {
            toast(result.body.message);
            reloadAfterAttendeeChange();
        } else {
            toast(result.body.message || '操作失败', true);
            btn.disabled = false;
        }
    });

    attendanceRows.addEventListener('click', async function (event) {
        var btn = event.target.closest('button[data-act]');
        if (!btn) {
            return;
        }
        btn.disabled = true;
        var result = await apiPost('api/teacher/signups', {
            action: 'attendance',
            activityId: attendanceActivityId,
            userId: btn.getAttribute('data-user'),
            status: btn.getAttribute('data-act')
        });
        if (result.body.code === 'SUCCESS') {
            toast('签到状态已修改');
            loadAttendance();
            loadActivities();
        } else {
            toast(result.body.message || '修改失败', true);
            btn.disabled = false;
        }
    });

    cancelEditBtn.addEventListener('click', resetForm);
    document.getElementById('newActivityBtn').addEventListener('click', openCreateForm);
    document.getElementById('refreshBtn').addEventListener('click', loadActivities);
    document.getElementById('closeAttendeeBtn').addEventListener('click', function () {
        attendeePanel.hidden = true;
    });
    document.getElementById('closeAttendanceBtn').addEventListener('click', function () {
        attendancePanel.hidden = true;
    });
    document.getElementById('closeCheckinBtn').addEventListener('click', function () {
        checkinPanel.hidden = true;
    });

    //从申请alert点过来的 直接打开对应活动的名单
    function openReviewFromUrl() {
        var params = new URLSearchParams(location.search);
        if (params.get('review') !== '1') {
            return;
        }
        var id = parseInt(params.get('activityId'), 10);
        if (!id) {
            return;
        }
        var a = findActivity(id);
        if (a) {
            openAttendees(a);
            history.replaceState(null, '', 'teacher.html');
        }
    }

    initPage('teacher').then(function (user) {
        if (user) {
            loadActivities().then(openReviewFromUrl);
        }
    });
})();
