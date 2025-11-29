const contextPath = window.location.pathname.split("/")[1];
document.getElementById("reportsFrame").src =
    "/" + contextPath + "/reports";

	
	function downloadReport() {
	    const ctx = window.location.pathname.split("/")[1];
	    window.location.href = "/" + ctx + "/report-pdf";
	}
