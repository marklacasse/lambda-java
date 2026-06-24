# 🎯 Contrast IAST Lambda POC - START HERE

Welcome! This directory contains everything you need to integrate Contrast IAST into AWS Lambda Java applications.

---

## ⚡ Quick Navigation

### 👤 **For Customers/Users**
Start here and follow the recommended path:

1. **First Time Setup?** → [CUSTOMER_DOCUMENTATION.md](CUSTOMER_DOCUMENTATION.md)
2. **Using Maven?** (Recommended) → [README_MAVEN_PLUGIN.md](README_MAVEN_PLUGIN.md)
3. **Need Full Details?** → [GENERIC_POC_INTEGRATION_GUIDE.md](GENERIC_POC_INTEGRATION_GUIDE.md)
4. **Want to Test?** → [TESTING_AND_VERIFICATION.md](TESTING_AND_VERIFICATION.md)
5. **Something Not Working?** → [GENERIC_POC_INTEGRATION_GUIDE.md#troubleshooting](GENERIC_POC_INTEGRATION_GUIDE.md) (Troubleshooting section)

### 📋 **For Contrast Team**
- **Delivery Status:** [DELIVERY_CHECKLIST.md](DELIVERY_CHECKLIST.md)
- **Documentation Overview:** [DOCUMENTATION_SUMMARY.md](DOCUMENTATION_SUMMARY.md)
- **POC Results:** [VERIFICATION_COMPLETE.md](VERIFICATION_COMPLETE.md)

### 📚 **For Everyone**
- **Full Navigation:** [INDEX.md](INDEX.md)
- **Quick Reference:** [MAVEN_INTEGRATION_QUICK_START.md](MAVEN_INTEGRATION_QUICK_START.md)

---

## 🚀 Recommended Path (35 minutes)

### **Using Official Contrast Maven Plugin** ⭐ (BEST)

```
1. Read README_MAVEN_PLUGIN.md (10 min)
   ├─ Understand Maven plugin benefits
   ├─ Review plugin configuration
   └─ Learn credential options
   
2. Follow MAVEN_INTEGRATION_QUICK_START.md (10 min)
   ├─ Add plugin to pom.xml
   ├─ Set credentials
   └─ Build your project
   
3. Complete GENERIC_POC_INTEGRATION_GUIDE.md Steps 3-8 (15 min)
   ├─ Create Lambda layer
   ├─ Configure Lambda function
   ├─ Deploy and test
   └─ Verify findings
```

**Total Time:** 35 minutes  
**Outcome:** Contrast agent deployed and XSS vulnerability detected

---

## 📖 Documentation Overview

| Document | Purpose | Read Time | Who? |
|----------|---------|-----------|------|
| **CUSTOMER_DOCUMENTATION.md** | Landing page & quick start | 5 min | Everyone |
| **README_MAVEN_PLUGIN.md** | Official plugin guide | 10 min | Maven users |
| **MAVEN_INTEGRATION_QUICK_START.md** | Maven quick reference | 10 min | Builders |
| **GENERIC_POC_INTEGRATION_GUIDE.md** | Complete guide (8 steps) | 30 min | Technical teams |
| **TESTING_AND_VERIFICATION.md** | Test procedures | 10 min | QA/DevOps |
| **VERIFICATION_COMPLETE.md** | POC results & metrics | 10 min | Decision makers |
| **INDEX.md** | Navigation hub | 5 min | Everyone |
| **DELIVERY_CHECKLIST.md** | Final status & next steps | 10 min | Contrast team |

---

## ⭐ Key Highlight: Official Contrast Maven Plugin

**Why This is Better:**

✅ **Official Contrast Tooling** - Maintained by Contrast team  
✅ **Automatic Downloads** - No manual JAR management  
✅ **CI/CD Ready** - Works with GitHub Actions, GitLab CI, Jenkins  
✅ **Version Controlled** - Track agent version in pom.xml  
✅ **Reproducible** - Same build, same results every time  
✅ **Secure** - Credentials managed safely  

**Official Documentation:**
https://contrastsecurity.dev/contrast-sdk-java/maven-plugin/plugin-info.html

---

## 🎯 Three Ways to Get the Agent

### Option 1: Maven Plugin (Recommended ⭐)
```bash
# Add to pom.xml, set credentials, run build
mvn clean package
# Agent automatically downloaded to ./lib/
```
**Documentation:** README_MAVEN_PLUGIN.md

### Option 2: Maven Central Direct
```bash
# Download directly from Maven Central
curl -O https://repo1.maven.org/maven2/com/contrastsecurity/contrast-agent/5.11.0/contrast-agent-5.11.0.jar
```
**Documentation:** GENERIC_POC_INTEGRATION_GUIDE.md - Option B

### Option 3: Contrast Portal or Support
```
Log in to Contrast TeamServer → Downloads → Java Agent
```
**Documentation:** GENERIC_POC_INTEGRATION_GUIDE.md - Options C & D

---

## 🔧 Setup Steps (High-Level)

```
Step 1: Get Agent JAR
       ↓
Step 2: Create Lambda Layer
       ↓
Step 3: Get Credentials
       ↓
Step 4: Configure Lambda
       ↓
Step 5: Deploy Code (if needed)
       ↓
Step 6: Test Agent
       ↓
Step 7: Send Traffic
       ↓
Step 8: Verify Findings
```

**Full Details:** [GENERIC_POC_INTEGRATION_GUIDE.md](GENERIC_POC_INTEGRATION_GUIDE.md)

---

## ✅ What to Expect

### After Following This Guide:

- ✅ Contrast agent initialized on Lambda
- ✅ Application appears in Contrast TeamServer
- ✅ Findings detected for XSS vulnerabilities
- ✅ SQL injection patterns identified
- ✅ Data flows tracked through your code
- ✅ Performance impact measured (<50ms per request)

### Expected Timeline:

- **Setup:** 30-45 minutes
- **Agent Init:** ~7-10 seconds (cold start)
- **Warm Invoke:** <500ms
- **First Findings:** 1-5 minutes (after test traffic)

---

## ❓ Common Questions

**Q: Which approach should I use?**  
**A:** Use the Maven Plugin (Option 1 above) - it's official Contrast tooling.

**Q: How long will this take?**  
**A:** 35-45 minutes for the full setup (less if you skip details).

**Q: Do I need to modify my code?**  
**A:** Only if using plain RequestHandler (we provide Jetty example). Frameworks like Spring work as-is.

**Q: What about Dynatrace?**  
**A:** Documented in GENERIC_POC_INTEGRATION_GUIDE.md - wrapper chaining strategy provided.

**Q: How much memory do I need?**  
**A:** 512MB Lambda minimum. Agent adds ~30-50MB.

**Q: Will this slow down my Lambda?**  
**A:** Cold start: +2-3 seconds (one-time). Warm invoke: <50ms overhead.

---

## 🆘 Something Not Working?

**Step 1:** Check [GENERIC_POC_INTEGRATION_GUIDE.md](GENERIC_POC_INTEGRATION_GUIDE.md) → Troubleshooting section

**Step 2:** Review [TESTING_AND_VERIFICATION.md](TESTING_AND_VERIFICATION.md) → Validation procedures

**Step 3:** Check CloudWatch logs:
```bash
aws logs tail /aws/lambda/your-function-name --follow
```

**Step 4:** Still stuck? Contact your Contrast account manager

---

## 📞 Next Steps

### For New Users:
1. Choose your path (Maven plugin recommended)
2. Read relevant documentation
3. Follow step-by-step guides
4. Test and verify
5. Reach out if you have questions

### For Contrast Support:
1. Review DELIVERY_CHECKLIST.md
2. Coordinate customer kickoff call
3. Provide ongoing support during DEV/INT phases
4. Plan production rollout

---

## 📊 Files in This Directory

```
lambda-java/
├── 00_START_HERE.md ← YOU ARE HERE
├── CUSTOMER_DOCUMENTATION.md (landing page)
├── GENERIC_POC_INTEGRATION_GUIDE.md (main guide)
├── README_MAVEN_PLUGIN.md (Maven recommended)
├── MAVEN_INTEGRATION_QUICK_START.md (Maven quick ref)
├── TESTING_AND_VERIFICATION.md (test procedures)
├── VERIFICATION_COMPLETE.md (POC results)
├── INDEX.md (navigation hub)
├── DELIVERY_CHECKLIST.md (final status)
├── DOCUMENTATION_SUMMARY.md (overview)
├── README.md (project overview)
├── src/ (example code)
├── pom.xml (Maven config)
├── target/lambda-iast-demo.jar (built app)
└── scripts/ (deployment automation)
```

---

## 🎓 Learning Path

### Beginner (I just want it to work)
→ Start: CUSTOMER_DOCUMENTATION.md → GENERIC_POC_INTEGRATION_GUIDE.md

### Advanced (I need all the details)
→ Start: README_MAVEN_PLUGIN.md → GENERIC_POC_INTEGRATION_GUIDE.md → INDEX.md

### CI/CD (I need to automate this)
→ Start: README_MAVEN_PLUGIN.md (see CI/CD examples section)

### Troubleshooting (Something's wrong)
→ Start: GENERIC_POC_INTEGRATION_GUIDE.md (Troubleshooting section)

---

## ✨ Ready?

Choose your path:

- **👤 I'm a customer setting this up** → [CUSTOMER_DOCUMENTATION.md](CUSTOMER_DOCUMENTATION.md)
- **🛠️ I'm using Maven** → [README_MAVEN_PLUGIN.md](README_MAVEN_PLUGIN.md)
- **📚 I want full details** → [GENERIC_POC_INTEGRATION_GUIDE.md](GENERIC_POC_INTEGRATION_GUIDE.md)
- **🧪 I want to test it** → [TESTING_AND_VERIFICATION.md](TESTING_AND_VERIFICATION.md)
- **📋 I'm on the Contrast team** → [DELIVERY_CHECKLIST.md](DELIVERY_CHECKLIST.md)

---

**Last Updated:** 2026-06-24  
**Status:** ✅ Production Ready  
**Recommendation:** Use Official Contrast Maven Plugin

🎉 **Let's get started!**
